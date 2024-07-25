package com.streamsets.pipeline.stage.destination.sdcipc;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   RPC("RPC"),
   ADVANCED("Advanced"),
   TLS("TLS");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{RPC, ADVANCED, TLS};
   }
}
