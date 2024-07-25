package com.streamsets.datacollector.websockets;

import java.util.Queue;
import org.eclipse.jetty.websocket.api.Session;
import org.eclipse.jetty.websocket.api.WebSocketAdapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BaseWebSocket extends WebSocketAdapter {
   private static final Logger LOG = LoggerFactory.getLogger(BaseWebSocket.class);
   private final String type;
   private final ListenerManager listenerManager;
   private final Queue queue;
   private Session webSocketSession = null;

   public BaseWebSocket(String type, ListenerManager listenerManager, Queue queue) {
      this.type = type;
      this.listenerManager = listenerManager;
      this.queue = queue;
   }

   public void onWebSocketConnect(Session session) {
      super.onWebSocketConnect(session);
      this.listenerManager.register(this);
      this.webSocketSession = session;
   }

   public void onWebSocketClose(int statusCode, String reason) {
      super.onWebSocketClose(statusCode, reason);
      this.listenerManager.unregister(this);
      --SDCWebSocketServlet.webSocketClients;
      this.webSocketSession = null;
   }

   public void onWebSocketError(Throwable cause) {
      super.onWebSocketError(cause);
      LOG.warn("WebSocket '{}' error: {}", new Object[]{this.type, cause.toString(), cause});
      this.listenerManager.unregister(this);
      --SDCWebSocketServlet.webSocketClients;
      this.webSocketSession = null;
   }

   public void notification(String message) {
      if (this.webSocketSession != null && this.webSocketSession.isOpen() && !this.queue.offer(new WebSocketMessage(this.webSocketSession, message))) {
         LOG.warn("WebSocket queue is full, discarding '{}' message", this.type);
      }

   }
}
