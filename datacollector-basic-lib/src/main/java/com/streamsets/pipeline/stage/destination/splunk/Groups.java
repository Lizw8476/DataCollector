package com.streamsets.pipeline.stage.destination.splunk;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   SPLUNK("Splunk"),
   HTTP("HTTP"),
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
      return new Groups[]{SPLUNK, HTTP, PROXY, TLS, LOGGING};
   }
}
