package com.streamsets.pipeline.lib.websocket;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   WEB_SOCKET("WebSocket"),
   CREDENTIALS("Credentials"),
   TLS("TLS"),
   DATA_FORMAT("Data Format");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{WEB_SOCKET, CREDENTIALS, TLS, DATA_FORMAT};
   }
}
