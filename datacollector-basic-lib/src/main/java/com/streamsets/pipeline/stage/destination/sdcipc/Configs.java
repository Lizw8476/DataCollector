package com.streamsets.pipeline.stage.destination.sdcipc;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.math.IntMath;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.tls.TlsConfigBean;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.URL;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLSocketFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Configs {
   private static final Logger LOG = LoggerFactory.getLogger(Configs.class);
   private static final String CONFIG_PREFIX = "config.";
   private static final String HOST_PORTS = "config.hostPorts";
   private static final int MAX_BACKOFF_WAIT = 300000;
   @ConfigDefBean(
      groups = {"TLS"}
   )
   public TlsConfigBean tlsConfigBean = new TlsConfigBean();
   @ConfigDef(
      required = true,
      type = Type.LIST,
      label = "SDC RPC Connection",
      description = "Connection information for the destination pipeline. Use the format <host>:<port>.",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "RPC"
   )
   public List hostPorts;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "SDC RPC ID",
      description = "User-defined ID. Must match the SDC RPC ID used in the SDC RPC origin of the destination pipeline.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "RPC"
   )
   public CredentialValue appId;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Verify Host In Server Certificate",
      description = "Disables server certificate hostname verification",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      group = "RPC",
      dependsOn = "tlsConfigBean.tlsEnabled",
      triggeredByValue = {"true"}
   )
   public boolean hostVerification;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "3",
      label = "Retries per Batch",
      displayPosition = 70,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED",
      min = 0L,
      max = 2147483647L
   )
   public int retriesPerBatch;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "30",
      label = "Back off period",
      description = "If set to non-zero, each retry will be spaced exponentially. For value 10, first retry will be done after 10 milliseconds, second retry after additional 100 milliseconds, third retry after additional second, ... The maximum wait time is 5 minutes.",
      displayPosition = 80,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED",
      min = 0L
   )
   public int backOff;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "5000",
      label = "Connection Timeout (ms)",
      displayPosition = 90,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED",
      min = 100L
   )
   public int connectionTimeOutMs;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "2000",
      label = "Read Timeout (ms)",
      displayPosition = 100,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED",
      min = 100L
   )
   public int readTimeOutMs;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Use Compression",
      displayPosition = 110,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED"
   )
   public boolean compression;
   boolean retryDuringValidation = false;
   @VisibleForTesting
   protected SSLSocketFactory sslSocketFactory;
   static final HostnameVerifier ACCEPT_ALL_HOSTNAME_VERIFIER = (s, sslSession) -> {
      return true;
   };

   public List init(Stage.Context context) {
      List issues = new ArrayList();
      boolean ok = this.validateHostPorts(context, issues);
      ok |= this.validateSecurity(context, issues);
      if (ok) {
         if (this.tlsConfigBean.isEnabled()) {
            this.sslSocketFactory = this.createSSLSocketFactory(context);
         }

         if (ok && !context.isPreview()) {
            List moreIssues = new ArrayList();
            this.validateConnectivity(context, moreIssues);

            for(int retryCount = 0; !moreIssues.isEmpty() && this.retryDuringValidation && retryCount < this.retriesPerBatch; ++retryCount) {
               this.backOffWait(retryCount);
               moreIssues.clear();
               this.validateConnectivity(context, moreIssues);
            }

            issues.addAll(moreIssues);
         }
      }

      return issues;
   }

   public void backOffWait(int retryCount) {
      if (retryCount > 0 && this.backOff > 0) {
         int waitTime;
         try {
            waitTime = IntMath.checkedPow(this.backOff, retryCount);
         } catch (ArithmeticException var4) {
            waitTime = 300000;
         }

         waitTime = Math.min(waitTime, 300000);
         if (!ThreadUtil.sleep((long)waitTime)) {
            LOG.info("Backoff waiting was interrupted");
         }

      }
   }

   boolean validateHostPorts(Stage.Context context, List issues) {
      if (this.hostPorts.isEmpty()) {
         issues.add(context.createConfigIssue(Groups.RPC.name(), "config.hostPorts", Errors.IPC_DEST_00, new Object[0]));
         return false;
      } else {
         Set uniqueHostPorts = new HashSet();
         Iterator var4 = this.hostPorts.iterator();

         while(var4.hasNext()) {
            String rawHostPort = (String)var4.next();
            if (rawHostPort == null) {
               issues.add(context.createConfigIssue(Groups.RPC.name(), "config.hostPorts", Errors.IPC_DEST_01, new Object[0]));
               return false;
            }

            String hostPort = rawHostPort.toLowerCase().trim();
            uniqueHostPorts.add(hostPort);

            try {
               InetAddress.getByName(this.getHost(hostPort));
            } catch (UnknownHostException var8) {
               LOG.error(Errors.IPC_DEST_02.getMessage(), new Object[]{hostPort, var8.toString(), var8});
               issues.add(context.createConfigIssue(Groups.RPC.name(), "config.hostPorts", Errors.IPC_DEST_02, new Object[]{hostPort}));
               return false;
            }

            try {
               int port = this.getPort(hostPort);
               if (port < 1 || port > 65535) {
                  issues.add(context.createConfigIssue(Groups.RPC.name(), "config.hostPorts", Errors.IPC_DEST_04, new Object[]{hostPort}));
                  return false;
               }
            } catch (IllegalArgumentException var9) {
               LOG.error(Errors.IPC_DEST_05.getMessage(), new Object[]{hostPort, var9.toString(), var9});
               issues.add(context.createConfigIssue(Groups.RPC.name(), "config.hostPorts", Errors.IPC_DEST_05, new Object[]{hostPort, var9.toString()}));
               return false;
            }
         }

         if (uniqueHostPorts.size() != this.hostPorts.size()) {
            issues.add(context.createConfigIssue(Groups.RPC.name(), "config.hostPorts", Errors.IPC_DEST_06, new Object[0]));
            return false;
         } else {
            return true;
         }
      }
   }

   private String getHost(String hostPort) {
      if (hostPort.contains("[") && hostPort.contains("]")) {
         return hostPort.substring(hostPort.indexOf(91) + 1, hostPort.indexOf(93));
      } else {
         return hostPort.contains(":") && hostPort.indexOf(58) == hostPort.lastIndexOf(58) ? hostPort.substring(0, hostPort.lastIndexOf(58)) : hostPort;
      }
   }

   private int getPort(String hostPort) {
      if (!hostPort.contains(":")) {
         throw new IllegalArgumentException("Destination does not include ':' port delimiter");
      } else {
         try {
            int port = Integer.parseInt(hostPort.substring(hostPort.lastIndexOf(58) + 1));
            return port;
         } catch (NumberFormatException var4) {
            throw new IllegalArgumentException(var4);
         }
      }
   }

   boolean validateSecurity(Stage.Context context, List issues) {
      boolean ok = true;
      if (this.tlsConfigBean.isEnabled()) {
         ok &= this.tlsConfigBean.init(context, "TLS", "tlsConfigBean.", issues);
      }

      return ok;
   }

   SSLSocketFactory createSSLSocketFactory(Stage.Context context) {
      return this.tlsConfigBean.getSslContext().getSocketFactory();
   }

   HttpURLConnection createConnection(URL url) throws IOException {
      return (HttpURLConnection)url.openConnection();
   }

   @VisibleForTesting
   public HttpURLConnection createConnection(String hostPort) throws IOException, StageException {
      return this.createConnection(hostPort, "/ipc/v1");
   }

   @VisibleForTesting
   public HttpURLConnection createConnection(String hostPort, String path) throws IOException, StageException {
      String scheme = this.tlsConfigBean.isEnabled() ? "https://" : "http://";
      URL url = new URL(scheme + hostPort.trim() + path);
      HttpURLConnection conn = this.createConnection(url);
      conn.setConnectTimeout(this.connectionTimeOutMs);
      conn.setReadTimeout(this.readTimeOutMs);
      if (this.tlsConfigBean.isEnabled()) {
         HttpsURLConnection sslConn = (HttpsURLConnection)conn;
         sslConn.setSSLSocketFactory(this.sslSocketFactory);
         if (!this.hostVerification) {
            sslConn.setHostnameVerifier(ACCEPT_ALL_HOSTNAME_VERIFIER);
         }
      }

      conn.setRequestProperty("X-SDC-APPLICATION-ID", this.appId.get());
      return conn;
   }

   void validateConnectivity(Stage.Context context, List issues) {
      boolean ok = false;
      List errors = new ArrayList();
      Iterator var5 = this.hostPorts.iterator();

      while(var5.hasNext()) {
         String hostPort = (String)var5.next();

         try {
            HttpURLConnection conn = this.createConnection(hostPort);
            conn.setRequestMethod("GET");
            conn.setDefaultUseCaches(false);
            if (conn.getResponseCode() == 200) {
               if ("ping".equals(conn.getHeaderField("X-SDC-PING"))) {
                  ok = true;
               } else {
                  issues.add(context.createConfigIssue(Groups.RPC.name(), "config.hostPorts", Errors.IPC_DEST_12, new Object[]{hostPort}));
               }
            } else {
               errors.add(Utils.format("'{}': {}", new Object[]{hostPort, conn.getResponseMessage()}));
            }
         } catch (Exception var8) {
            errors.add(Utils.format("'{}': {}", new Object[]{hostPort, var8.toString()}));
         }
      }

      if (!ok) {
         issues.add(context.createConfigIssue(null, null, Errors.IPC_DEST_15, new Object[]{errors}));
      }

   }
}
