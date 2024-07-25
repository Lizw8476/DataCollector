package com.streamsets.pipeline.stage.origin.restservice;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   HTTP("HTTP"),
   DATA_FORMAT("Data Format"),
   TLS("TLS"),
   HTTP_RESPONSE("HTTP Response");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{HTTP, DATA_FORMAT, TLS, HTTP_RESPONSE};
   }
}
