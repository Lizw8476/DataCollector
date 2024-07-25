package com.streamsets.pipeline.stage.destination.websocket;

import com.google.common.collect.Lists;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import com.streamsets.pipeline.lib.http.Errors;
import com.streamsets.pipeline.lib.tls.TlsConfigBean;
import com.streamsets.pipeline.lib.websocket.Groups;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.eclipse.jetty.util.ssl.SslContextFactory;
import org.eclipse.jetty.websocket.api.Session;
import org.eclipse.jetty.websocket.client.ClientUpgradeRequest;
import org.eclipse.jetty.websocket.client.WebSocketClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WebSocketTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(WebSocketTarget.class);
   private static final String DATA_FORMAT_CONFIG_PREFIX = "conf.dataFormatConfig.";
   private static final String RESOURCE_URL_CONFIG = "conf.resourceUrl";
   private static final String HEADERS_CONFIG = "conf.headers";
   private final WebSocketTargetConfig conf;
   private DataGeneratorFactory generatorFactory;
   private ErrorRecordHandler errorRecordHandler;
   private WebSocketClient webSocketClient = null;

   WebSocketTarget(WebSocketTargetConfig conf) {
      this.conf = conf;
   }

   protected List init() {
      List issues = super.init();
      String resourceUrl = this.conf.resourceUrl.toLowerCase();
      if (!resourceUrl.startsWith("ws://") && !resourceUrl.startsWith("wss://")) {
         LOG.error("Invalid URL: " + this.conf.resourceUrl);
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.WEB_SOCKET.name(), "conf.resourceUrl", Errors.HTTP_51, new Object[]{this.conf.resourceUrl}));
      }

      try {
         new URI(this.conf.resourceUrl);
      } catch (URISyntaxException var5) {
         LOG.error("Invalid URL: " + this.conf.resourceUrl, var5);
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.WEB_SOCKET.name(), "conf.resourceUrl", Errors.HTTP_52, new Object[]{var5.toString()}));
      }

      ListIterator iter = this.conf.headers.listIterator();

      while(iter.hasNext()) {
         HeaderBean header = (HeaderBean)iter.next();
         if (header.key.isEmpty()) {
            if (header.value.get().isEmpty()) {
               LOG.info("Ignoring empty header.");
               iter.remove();
            } else {
               LOG.error("Invalid header with empty name: header with value '{}'.", header.value.get());
               issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.WEB_SOCKET.name(), "conf.headers", Errors.HTTP_53, new Object[]{String.format("header with value '%s' has no name", header.value.get())}));
            }
         }
      }

      if (issues.isEmpty() && this.conf.tlsConfig.isEnabled()) {
         this.conf.tlsConfig.init(this.getContext(), Groups.TLS.name(), "conf.tlsConfig.", issues);
      }

      this.createWebSocketClient();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      if (issues.isEmpty()) {
         this.conf.dataGeneratorFormatConfig.init(this.getContext(), this.conf.dataFormat, Groups.WEB_SOCKET.name(), "conf.dataFormatConfig.", issues);
         if (issues.isEmpty()) {
            this.generatorFactory = this.conf.dataGeneratorFormatConfig.getDataGeneratorFactory();
         }
      }

      return issues;
   }

   private void createWebSocketClient() {
      try {
         String resourceUrl = this.conf.resourceUrl.toLowerCase();
         if (resourceUrl.startsWith("wss")) {
            SslContextFactory sslContextFactory = new SslContextFactory.Server();
            TlsConfigBean tlsConf = this.conf.tlsConfig;
            if (tlsConf.getTrustStore() != null) {
               sslContextFactory.setTrustStore(tlsConf.getTrustStore());
            } else {
               if (tlsConf.trustStoreFilePath != null) {
                  sslContextFactory.setTrustStorePath(tlsConf.trustStoreFilePath);
               }

               if (tlsConf.trustStoreType != null) {
                  sslContextFactory.setTrustStoreType(tlsConf.trustStoreType.getJavaValue());
               }
            }

            if (tlsConf.trustStorePassword != null) {
               sslContextFactory.setTrustStorePassword(tlsConf.trustStorePassword.get());
            }

            if (tlsConf != null && tlsConf.isEnabled() && tlsConf.isInitialized()) {
               sslContextFactory.setSslContext(tlsConf.getSslContext());
               sslContextFactory.setIncludeCipherSuites(tlsConf.getFinalCipherSuites());
               sslContextFactory.setIncludeProtocols(tlsConf.getFinalProtocols());
            }

            this.webSocketClient = new WebSocketClient(sslContextFactory);
         } else {
            this.webSocketClient = new WebSocketClient();
         }

      } catch (Exception var4) {
         throw new IllegalArgumentException(this.conf.resourceUrl, var4);
      }
   }

   public void write(Batch batch) throws StageException {
      Session wsSession = null;

      try {
         WebSocketTargetSocket webSocketTargetSocket = new WebSocketTargetSocket(this.conf, this.generatorFactory, this.errorRecordHandler, batch);
         this.webSocketClient.start();
         URI webSocketUri = new URI(this.conf.resourceUrl);
         ClientUpgradeRequest request = new ClientUpgradeRequest();
         Iterator var6 = this.conf.headers.iterator();

         while(var6.hasNext()) {
            HeaderBean header = (HeaderBean)var6.next();
            request.setHeader(header.key, header.value.get());
         }

         Future connectFuture = this.webSocketClient.connect(webSocketTargetSocket, webSocketUri, request);
         wsSession = (Session)connectFuture.get();
         if (!webSocketTargetSocket.awaitClose(this.conf.maxRequestCompletionSecs, TimeUnit.SECONDS)) {
            throw new RuntimeException("Failed to send all records in maximum wait time.");
         }
      } catch (Exception var16) {
         LOG.error(Errors.HTTP_50.getMessage(), var16.toString(), var16);
         this.errorRecordHandler.onError(Lists.newArrayList(batch.getRecords()), throwStageException(var16));
      } finally {
         if (wsSession != null) {
            wsSession.close();
         }

         try {
            this.webSocketClient.stop();
         } catch (Exception var15) {
            LOG.error(Errors.HTTP_50.getMessage(), var15.toString(), var15);
         }

      }

   }

   private static StageException throwStageException(Exception e) {
      if (e instanceof RuntimeException) {
         Throwable cause = e.getCause();
         if (cause != null) {
            return new StageException(Errors.HTTP_50, new Object[]{cause, cause});
         }
      } else if (e instanceof StageException) {
         return (StageException)e;
      }

      return new StageException(Errors.HTTP_50, new Object[]{e, e});
   }

   public void destroy() {
      super.destroy();
   }
}
