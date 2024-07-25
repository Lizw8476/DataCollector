package com.streamsets.pipeline.stage.origin.websocket;

import org.eclipse.jetty.websocket.api.Session;
import org.eclipse.jetty.websocket.api.annotations.OnWebSocketClose;
import org.eclipse.jetty.websocket.api.annotations.OnWebSocketConnect;
import org.eclipse.jetty.websocket.api.annotations.OnWebSocketError;
import org.eclipse.jetty.websocket.api.annotations.OnWebSocketMessage;
import org.eclipse.jetty.websocket.api.annotations.WebSocket;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@WebSocket
public class WebSocketTestConnector extends WebSocketConnector {
   private static final Logger LOG = LoggerFactory.getLogger(WebSocketTestConnector.class);

   @OnWebSocketConnect
   public void onConnect(Session session) {
   }

   @OnWebSocketClose
   public void onClose(int statusCode, String reason) {
   }

   @OnWebSocketError
   public void onWebSocketError(Throwable cause) {
      LOG.error("WebSocket Test Error", cause);
   }

   @OnWebSocketMessage
   public void onMessage(String message) {
   }

   @OnWebSocketMessage
   public void onMessage(byte[] payload, int offset, int len) {
   }

   protected WebSocketTestConnector(WebSocketTestConnectorBuilder b) {
      super(b);
   }

   public static WebSocketTestConnectorBuilder builder() {
      return new WebSocketTestConnectorBuilderImpl();
   }

   private static final class WebSocketTestConnectorBuilderImpl extends WebSocketTestConnectorBuilder {
      private WebSocketTestConnectorBuilderImpl() {
      }

      protected WebSocketTestConnectorBuilderImpl self() {
         return this;
      }

      public WebSocketTestConnector build() {
         return new WebSocketTestConnector(this);
      }

      // $FF: synthetic method
      WebSocketTestConnectorBuilderImpl(Object x0) {
         this();
      }
   }

   public abstract static class WebSocketTestConnectorBuilder extends WebSocketConnector.WebSocketConnectorBuilder {
      protected abstract WebSocketTestConnectorBuilder self();

      public abstract WebSocketTestConnector build();

      public String toString() {
         return "WebSocketTestConnector.WebSocketTestConnectorBuilder(super=" + super.toString() + ")";
      }
   }
}
