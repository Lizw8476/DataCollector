package com.streamsets.pipeline.stage.origin.opcua;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   OPC_UA("OPC UA"),
   NODE_IDS("NodeIds"),
   ENCODING_LIMITS("Encoding Limits"),
   SECURITY("Security");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{OPC_UA, NODE_IDS, ENCODING_LIMITS, SECURITY};
   }
}
