package com.streamsets.pipeline.stage.destination.syslog;

import com.cloudbees.syslog.Facility;
import com.cloudbees.syslog.Severity;
import com.cloudbees.syslog.SyslogMessage;
import com.cloudbees.syslog.sender.TcpSyslogMessageSender;
import com.cloudbees.syslog.sender.UdpSyslogMessageSender;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.RecordTarget;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.service.dataformats.DataFormatGeneratorService;
import com.streamsets.pipeline.api.service.dataformats.DataGenerator;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.security.KeyManagementException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.UnrecoverableKeyException;
import java.security.cert.CertificateException;
import java.util.Date;
import java.util.List;
import javax.net.ssl.KeyManager;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import org.apache.http.ssl.SSLContextBuilder;

public class SyslogTarget extends RecordTarget {
   private static final String tcpPostfix = "\n";
   private final SyslogTargetConfig config;
   private ELEval hostnameElEval;
   private ELEval appNameElEval;
   private ELEval timestampElEval;
   private ELEval facilityEval;
   private ELEval severityEval;
   private ELEval messageIdElEval;
   private ELEval processIdElEval;
   private ELVars elVars;
   private DataFormatGeneratorService generatorService = null;
   private ByteArrayOutputStream baos = null;
   private UdpSyslogMessageSender udpSender = null;
   private TcpSyslogMessageSender tcpSender = null;

   SyslogTarget(SyslogTargetConfig config) {
      this.config = config;
   }

   private static Object resolveEL(ELEval elEval, ELVars elVars, String configValue, Class returnType) throws ELEvalException {
      return elEval.eval(elVars, configValue, returnType);
   }

   protected List init() {
      List issues = super.init();
      this.elVars = ((Target.Context)this.getContext()).createELVars();
      this.generatorService = (DataFormatGeneratorService)((Target.Context)this.getContext()).getService(DataFormatGeneratorService.class);
      this.baos = new ByteArrayOutputStream();
      this.hostnameElEval = ((Target.Context)this.getContext()).createELEval("hostnameEL");
      this.appNameElEval = ((Target.Context)this.getContext()).createELEval("appNameEL");
      this.timestampElEval = ((Target.Context)this.getContext()).createELEval("timestampEL");
      this.facilityEval = ((Target.Context)this.getContext()).createELEval("facilityEL");
      this.severityEval = ((Target.Context)this.getContext()).createELEval("severityEL");
      this.messageIdElEval = ((Target.Context)this.getContext()).createELEval("messageIdEL");
      this.processIdElEval = ((Target.Context)this.getContext()).createELEval("processIdEL");
      if (this.config.protocol.equals("TCP")) {
         this.tcpSender = new TcpSyslogMessageSender();
         this.tcpSender.setSyslogServerHostname(this.config.serverName);
         this.tcpSender.setSyslogServerPort(this.config.serverPort);
         this.tcpSender.setSsl(this.config.useSsl);
         this.tcpSender.setSocketConnectTimeoutInMillis(this.config.timeout);
         this.tcpSender.setMaxRetryCount(this.config.retries);
         this.tcpSender.setPostfix("\n");
         if (this.config.useSsl) {
            FileInputStream fileInputStream = null;

            try {
               SSLContext sslContext = null;
               KeyStore keyStore;
               if (this.config.useTls) {
                  if (this.config.useMtls) {
                     try {
                        keyStore = KeyStore.getInstance("JKS");
                        fileInputStream = new FileInputStream(this.config.keyStorePath);
                        keyStore.load(fileInputStream, this.config.keyStorePassword.get().toCharArray());
                        sslContext = SSLContextBuilder.create().loadTrustMaterial(new File(this.config.trustStorePath), this.config.trustStorePassword.get().toCharArray()).loadKeyMaterial(keyStore, this.config.keyStorePassword.get().toCharArray()).build();
                     } catch (IOException var16) {
                        throw new StageException(Errors.SYSLOG_01, new Object[]{var16});
                     }
                  } else {
                     sslContext = SSLContextBuilder.create().loadTrustMaterial(new File(this.config.trustStorePath), this.config.trustStorePassword.get().toCharArray()).build();
                  }
               } else {
                  sslContext = SSLContext.getInstance("SSL");
                  keyStore = KeyStore.getInstance(KeyStore.getDefaultType());
                  fileInputStream = new FileInputStream(this.config.trustStorePath);
                  keyStore.load(fileInputStream, this.config.trustStorePassword.get().toCharArray());
                  TrustManagerFactory trustManagerFactory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
                  trustManagerFactory.init(keyStore);
                  sslContext.init((KeyManager[])null, trustManagerFactory.getTrustManagers(), null);
               }

               this.tcpSender.setSSLContext(sslContext);
            } catch (NoSuchAlgorithmException var17) {
               throw new StageException(Errors.SYSLOG_01, new Object[]{var17});
            } catch (IOException var18) {
               CustomIOException cioe = new CustomIOException("Truststore was tampered with, or password was incorrect", var18);
               throw new StageException(Errors.SYSLOG_01, new Object[]{cioe});
            } catch (KeyStoreException | CertificateException | UnrecoverableKeyException | KeyManagementException var19) {
               throw new StageException(Errors.SYSLOG_00, new Object[]{var19});
            } finally {
               if (null != fileInputStream) {
                  try {
                     fileInputStream.close();
                  } catch (IOException var15) {
                     throw new StageException(Errors.SYSLOG_01, new Object[]{var15});
                  }
               }

            }
         }
      } else {
         this.udpSender = new UdpSyslogMessageSender();
         this.udpSender.setSyslogServerHostname(this.config.serverName);
         this.udpSender.setSyslogServerPort(this.config.serverPort);
         this.udpSender.setMessageFormat(this.config.messageFormat);
      }

      return issues;
   }

   public void destroy() {
      super.destroy();
   }

   protected void write(Record record) throws StageException {
      RecordEL.setRecordInContext(this.elVars, record);
      TimeNowEL.setTimeNowInContext(this.elVars, new Date());

      try {
         String hostname = (String)resolveEL(this.hostnameElEval, this.elVars, this.config.hostnameEL, String.class);
         Date timestamp = (Date)resolveEL(this.timestampElEval, this.elVars, this.config.timestampEL, Date.class);
         String facilityStr = (String)resolveEL(this.facilityEval, this.elVars, this.config.facilityEL, String.class);
         String severityStr = (String)resolveEL(this.severityEval, this.elVars, this.config.severityEL, String.class);
         String appName = (String)resolveEL(this.appNameElEval, this.elVars, this.config.appNameEL, String.class);
         String messageId = (String)resolveEL(this.messageIdElEval, this.elVars, this.config.messageIdEL, String.class);
         String processId = (String)resolveEL(this.processIdElEval, this.elVars, this.config.processIdEL, String.class);
         this.baos.reset();
         DataGenerator generator = this.generatorService.getGenerator(this.baos);
         generator.write(record);
         generator.close();
         String messageVal = new String(this.baos.toByteArray());
         Facility facility = Facility.fromNumericalCode(Integer.parseInt(facilityStr));
         Severity severity = Severity.fromNumericalCode(Integer.parseInt(severityStr));
         SyslogMessage message = (new SyslogMessage()).withMsg(messageVal).withHostname(hostname).withTimestamp(timestamp).withFacility(facility).withSeverity(severity);
         if (!appName.equals("")) {
            message.setAppName(appName);
         }

         if (!messageId.equals("")) {
            message.setMsgId(messageId);
         }

         if (!processId.equals("")) {
            message.setProcId(processId);
         }

         if (this.config.protocol.equals("TCP")) {
            this.tcpSender.sendMessage(message);
         } else {
            this.udpSender.sendMessage(message);
         }

      } catch (Exception var14) {
         throw new OnRecordErrorException(Errors.SYSLOG_01, new Object[]{var14});
      }
   }
}
