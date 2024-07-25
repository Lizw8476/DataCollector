package com.streamsets.pipeline.stage.origin.websocket;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.http.AuthenticationType;
import com.streamsets.pipeline.lib.websocket.Errors;
import com.streamsets.pipeline.lib.websocket.WebSocketCommon;
import java.net.URI;
import java.util.Iterator;
import java.util.concurrent.Callable;
import java.util.concurrent.Future;
import org.eclipse.jetty.websocket.api.Session;
import org.eclipse.jetty.websocket.client.ClientUpgradeRequest;
import org.eclipse.jetty.websocket.client.WebSocketClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class WebSocketConnector implements Callable {
   private static final Logger LOG = LoggerFactory.getLogger(WebSocketConnector.class);
   private final WebSocketClientSourceConfigBean conf;
   private final WebSocketClient webSocketClient;
   private Session wsSession;

   public Void call() {
      try {
         this.connect();
      } catch (Exception var5) {
         throw new StageException(Errors.WEB_SOCKET_01, new Object[]{var5, var5});
      } finally {
         if (this.wsSession != null) {
            this.wsSession.close();
         }

      }

      return null;
   }

   void connect() throws Exception {
      if (!this.webSocketClient.isRunning()) {
         this.webSocketClient.start();
      }

      URI webSocketUri = new URI(this.conf.resourceUrl);
      ClientUpgradeRequest request = this.createRequest();
      Future connectFuture = this.webSocketClient.connect(this, webSocketUri, request);
      this.wsSession = (Session)connectFuture.get();
   }

   private ClientUpgradeRequest createRequest() {
      ClientUpgradeRequest request = new ClientUpgradeRequest();
      Iterator var2 = this.conf.headers.keySet().iterator();

      String errorCause;
      while(var2.hasNext()) {
         errorCause = (String)var2.next();
         request.setHeader(errorCause, (String)this.conf.headers.get(errorCause));
      }

      String basicAuthHeader;
      if (this.conf.proxyConfig.useProxyCredentials) {
         try {
            basicAuthHeader = WebSocketCommon.generateBasicAuthHeader(this.conf.proxyConfig.proxyUsername.get(), this.conf.proxyConfig.proxyPassword.get());
            request.setHeader("Authorization", basicAuthHeader);
         } catch (Exception var4) {
            errorCause = ErrorInformationRetriever.retrieveErrorCause(var4);
            LOG.error(ErrorLogFormatter.formatException(Errors.WEB_SOCKET_05, var4, new Object[]{errorCause}));
            throw new StageException(Errors.WEB_SOCKET_05, new Object[]{errorCause});
         }
      } else if (this.conf.authType.equals(AuthenticationType.BASIC)) {
         basicAuthHeader = WebSocketCommon.generateBasicAuthHeader(this.conf.basicAuth.username.get(), this.conf.basicAuth.password.get());
         request.setHeader("Authorization", basicAuthHeader);
      }

      return request;
   }

   public abstract void onConnect(Session var1);

   public abstract void onClose(int var1, String var2);

   public abstract void onWebSocketError(Throwable var1);

   public abstract void onMessage(String var1);

   public abstract void onMessage(byte[] var1, int var2, int var3);

   protected WebSocketConnector(WebSocketConnectorBuilder b) {
      this.conf = b.conf;
      this.webSocketClient = b.webSocketClient;
      this.wsSession = b.wsSession;
   }

   public WebSocketClientSourceConfigBean getConf() {
      return this.conf;
   }

   public WebSocketClient getWebSocketClient() {
      return this.webSocketClient;
   }

   public Session getWsSession() {
      return this.wsSession;
   }

   public abstract static class WebSocketConnectorBuilder {
      private WebSocketClientSourceConfigBean conf;
      private WebSocketClient webSocketClient;
      private Session wsSession;

      public WebSocketConnectorBuilder conf(WebSocketClientSourceConfigBean conf) {
         this.conf = conf;
         return this.self();
      }

      public WebSocketConnectorBuilder webSocketClient(WebSocketClient webSocketClient) {
         this.webSocketClient = webSocketClient;
         return this.self();
      }

      public WebSocketConnectorBuilder wsSession(Session wsSession) {
         this.wsSession = wsSession;
         return this.self();
      }

      protected abstract WebSocketConnectorBuilder self();

      public abstract WebSocketConnector build();

      public String toString() {
         return "WebSocketConnector.WebSocketConnectorBuilder(conf=" + this.conf + ", webSocketClient=" + this.webSocketClient + ", wsSession=" + this.wsSession + ")";
      }
   }
}
