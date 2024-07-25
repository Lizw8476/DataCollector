package com.streamsets.datacollector.websockets;

import java.io.IOException;
import org.eclipse.jetty.websocket.api.Session;

public class WebSocketMessage {
   private final Session webSocketSession;
   private final String message;

   public WebSocketMessage(Session webSocketSession, String message) {
      this.webSocketSession = webSocketSession;
      this.message = message;
   }

   public void send() throws IOException {
      if (this.webSocketSession.isOpen()) {
         this.webSocketSession.getRemote().sendString(this.message);
      }

   }
}
