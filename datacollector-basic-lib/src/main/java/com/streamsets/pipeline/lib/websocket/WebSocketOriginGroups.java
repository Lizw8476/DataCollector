package com.streamsets.pipeline.lib.websocket;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum WebSocketOriginGroups implements Label {
   WEB_SOCKET("WebSocket"),
   CREDENTIALS("Credentials"),
   TLS("TLS"),
   DATA_FORMAT("Data Format"),
   WEB_SOCKET_RESPONSE("WebSocket Response"),
   ADVANCED("Advanced");

   private final String label;

   private WebSocketOriginGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static WebSocketOriginGroups[] $values() {
      return new WebSocketOriginGroups[]{WEB_SOCKET, CREDENTIALS, TLS, DATA_FORMAT, WEB_SOCKET_RESPONSE, ADVANCED};
   }
}
