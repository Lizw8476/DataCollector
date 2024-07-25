package com.streamsets.pipeline.stage.origin.websocket;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.websocket.Errors;
import java.io.IOException;
import org.apache.commons.lang.StringUtils;
import org.eclipse.jetty.websocket.api.Session;
import org.eclipse.jetty.websocket.api.annotations.OnWebSocketClose;
import org.eclipse.jetty.websocket.api.annotations.OnWebSocketConnect;
import org.eclipse.jetty.websocket.api.annotations.OnWebSocketError;
import org.eclipse.jetty.websocket.api.annotations.OnWebSocketMessage;
import org.eclipse.jetty.websocket.api.annotations.WebSocket;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@WebSocket
public class WebSocketContentConnector extends WebSocketConnector {
   private static final Logger LOG = LoggerFactory.getLogger(WebSocketContentConnector.class);
   private final Stage.Context context;
   private final MessageProcessor messageProcessor;
   private final ErrorReporter errorReporter;
   private final String content;

   @OnWebSocketConnect
   public void onConnect(Session session) {
      if (StringUtils.isNotEmpty(this.content)) {
         try {
            session.getRemote().sendString(this.content);
         } catch (IOException var3) {
            this.errorReporter.report(var3);
            LOG.error(ErrorLogFormatter.formatException(Errors.WEB_SOCKET_04, var3, new Object[]{ErrorInformationRetriever.retrieveErrorCause(var3)}));
         }
      }

   }

   @OnWebSocketClose
   public void onClose(int statusCode, String reason) {
      if (!this.context.isPreview() && !this.context.isStopped()) {
         if (statusCode != 1000) {
            LOG.error("WebSocket Connection closed: {} - {}", statusCode, reason);

            try {
               this.connect();
            } catch (Exception var4) {
               throw new StageException(Errors.WEB_SOCKET_01, new Object[]{var4, var4});
            }
         }

      }
   }

   @OnWebSocketError
   public void onWebSocketError(Throwable cause) {
      LOG.warn("WebSocket Error", cause);
      if (!this.context.isPreview() && !this.context.isStopped()) {
         try {
            this.connect();
         } catch (Exception var3) {
            LOG.error(ErrorLogFormatter.formatException(Errors.WEB_SOCKET_01, var3, new Object[]{ErrorInformationRetriever.retrieveErrorCause(var3)}));
         }

      }
   }

   @OnWebSocketMessage
   public void onMessage(String message) {
      this.messageProcessor.processMessage(this.getWsSession(), message);
   }

   @OnWebSocketMessage
   public void onMessage(byte[] payload, int offset, int len) {
      this.messageProcessor.processBytes(this.getWsSession(), payload, offset, len);
   }

   protected WebSocketContentConnector(WebSocketContentConnectorBuilder b) {
      super(b);
      this.context = b.context;
      this.messageProcessor = b.messageProcessor;
      this.errorReporter = b.errorReporter;
      this.content = b.content;
   }

   public static WebSocketContentConnectorBuilder builder() {
      return new WebSocketContentConnectorBuilderImpl();
   }

   public abstract static class WebSocketContentConnectorBuilder extends WebSocketConnector.WebSocketConnectorBuilder {
      private Stage.Context context;
      private MessageProcessor messageProcessor;
      private ErrorReporter errorReporter;
      private String content;

      public WebSocketContentConnectorBuilder context(Stage.Context context) {
         this.context = context;
         return this.self();
      }

      public WebSocketContentConnectorBuilder messageProcessor(MessageProcessor messageProcessor) {
         this.messageProcessor = messageProcessor;
         return this.self();
      }

      public WebSocketContentConnectorBuilder errorReporter(ErrorReporter errorReporter) {
         this.errorReporter = errorReporter;
         return this.self();
      }

      public WebSocketContentConnectorBuilder content(String content) {
         this.content = content;
         return this.self();
      }

      protected abstract WebSocketContentConnectorBuilder self();

      public abstract WebSocketContentConnector build();

      public String toString() {
         return "WebSocketContentConnector.WebSocketContentConnectorBuilder(super=" + super.toString() + ", context=" + this.context + ", messageProcessor=" + this.messageProcessor + ", errorReporter=" + this.errorReporter + ", content=" + this.content + ")";
      }
   }

   private static final class WebSocketContentConnectorBuilderImpl extends WebSocketContentConnectorBuilder {
      private WebSocketContentConnectorBuilderImpl() {
      }

      protected WebSocketContentConnectorBuilderImpl self() {
         return this;
      }

      public WebSocketContentConnector build() {
         return new WebSocketContentConnector(this);
      }

      // $FF: synthetic method
      WebSocketContentConnectorBuilderImpl(Object x0) {
         this();
      }
   }
}
