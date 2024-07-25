package com.streamsets.pipeline.stage.processor.controlHub;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   HTTP("HTTP"),
   CREDENTIALS("Credentials"),
   PROXY("Proxy"),
   TLS("TLS"),
   LOGGING("Logging");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{HTTP, CREDENTIALS, PROXY, TLS, LOGGING};
   }
}
