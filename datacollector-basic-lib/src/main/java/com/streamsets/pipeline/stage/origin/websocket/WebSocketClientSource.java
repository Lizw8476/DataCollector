package com.streamsets.pipeline.stage.origin.websocket;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.microservice.ResponseConfigBean;
import com.streamsets.pipeline.lib.websocket.Errors;
import com.streamsets.pipeline.lib.websocket.Groups;
import com.streamsets.pipeline.lib.websocket.WebSocketCommon;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.eclipse.jetty.websocket.client.WebSocketClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WebSocketClientSource implements PushSource {
   private static final Logger LOG = LoggerFactory.getLogger(WebSocketClientSource.class);
   private static final String RESOURCE_URL_CONFIG = "conf.resourceUrl";
   @VisibleForTesting
   protected PushSource.Context context;
   private final WebSocketClientSourceConfigBean conf;
   private final ResponseConfigBean responseConfig;
   private final ErrorReporter errorReporter;
   private WebSocketClient webSocketClient = null;
   private WebSocketConnector webSocketConnector = null;
   private MessageProcessor messageProcessor = null;

   WebSocketClientSource(WebSocketClientSourceConfigBean conf, ResponseConfigBean responseConfig) {
      this.conf = conf;
      this.responseConfig = responseConfig;
      this.errorReporter = new ErrorReporter();
   }

   public int getNumberOfThreads() {
      return 1;
   }

   public List init(Stage.Info info, PushSource.Context context) {
      List issues = new ArrayList();
      this.context = context;
      this.initUrl(issues);
      if (issues.isEmpty()) {
         this.webSocketClient = WebSocketCommon.createWebSocketClient(this.conf.resourceUrl, this.conf.tlsConfig, this.conf.proxyConfig);
         this.webSocketClient.setMaxIdleTimeout(0L);
         this.testWebSocketConnector(issues);
      }

      if (issues.isEmpty()) {
         this.webSocketConnector = this.initWebSocketConnector(issues);
      }

      return issues;
   }

   @VisibleForTesting
   protected void initUrl(List issues) {
      String resourceUrl = this.conf.resourceUrl.toLowerCase();
      if (!resourceUrl.startsWith("ws://") && !resourceUrl.startsWith("wss://")) {
         LOG.error("Invalid URL: {}", this.conf.resourceUrl);
         issues.add(this.context.createConfigIssue(Groups.WEB_SOCKET.name(), "conf.resourceUrl", Errors.WEB_SOCKET_02, new Object[]{this.conf.resourceUrl}));
      }

      try {
         new URI(this.conf.resourceUrl);
      } catch (URISyntaxException var4) {
         LOG.error("Invalid URL: " + this.conf.resourceUrl, var4);
         issues.add(this.context.createConfigIssue(Groups.WEB_SOCKET.name(), "conf.resourceUrl", Errors.WEB_SOCKET_02, new Object[]{var4.toString()}));
      }

   }

   private void testWebSocketConnector(List issues) {
      try {
         WebSocketTestConnector testConnector = ((WebSocketTestConnector.WebSocketTestConnectorBuilder)((WebSocketTestConnector.WebSocketTestConnectorBuilder)WebSocketTestConnector.builder().conf(this.conf)).webSocketClient(this.webSocketClient)).build();
         testConnector.call();
      } catch (Exception var3) {
         issues.add(this.context.createConfigIssue(Groups.WEB_SOCKET.name(), "conf.resourceUrl", Errors.WEB_SOCKET_01, new Object[]{var3.toString()}));
      }

   }

   private WebSocketConnector initWebSocketConnector(List issues) {
      this.messageProcessor = new MessageProcessor(this.context, this.getNumberOfThreads(), this.conf.dataFormat, this.conf.dataFormatConfig, this.responseConfig, this.errorReporter);
      this.messageProcessor.init(issues);
      return ((WebSocketContentConnector.WebSocketContentConnectorBuilder)((WebSocketContentConnector.WebSocketContentConnectorBuilder)WebSocketContentConnector.builder().context(this.context).conf(this.conf)).content(this.conf.requestBody).webSocketClient(this.webSocketClient)).messageProcessor(this.messageProcessor).errorReporter(this.errorReporter).build();
   }

   public void produce(Map map, int i) throws StageException {
      ExecutorService executor = Executors.newSingleThreadExecutor();

      try {
         ExecutorCompletionService completionService = new ExecutorCompletionService(executor);
         completionService.submit(this.webSocketConnector);

         while(!this.context.isStopped()) {
            this.dispatchHttpReceiverErrors(100L);
         }

         completionService.take().get();
      } catch (ExecutionException var9) {
         if (var9.getCause() instanceof StageException) {
            throw (StageException)var9.getCause();
         }

         LOG.error("ExecutionException when attempting to wait for WebSocket runnable to complete, after context was stopped: {}", var9.getMessage(), var9);
      } catch (InterruptedException var10) {
         LOG.warn("InterruptedException when attempting to wait for WebSocket runnable to complete, after context was stopped: {}", var10.getMessage(), var10);
         Thread.currentThread().interrupt();
      } finally {
         if (!executor.isTerminated()) {
            executor.shutdown();
         }

      }

   }

   private void dispatchHttpReceiverErrors(long intervalMillis) {
      if (intervalMillis > 0L) {
         try {
            Thread.sleep(intervalMillis);
         } catch (InterruptedException var5) {
         }
      }

      Iterator var3 = this.errorReporter.drain().iterator();

      while(var3.hasNext()) {
         Exception exception = (Exception)var3.next();
         this.context.reportError(exception);
      }

   }

   public void destroy() {
      if (this.messageProcessor != null) {
         this.messageProcessor.destroy();
      }

      if (this.webSocketClient != null) {
         try {
            this.webSocketClient.stop();
         } catch (Exception var2) {
            LOG.error(Errors.WEB_SOCKET_03.getMessage(), var2, var2);
         }
      }

   }
}
