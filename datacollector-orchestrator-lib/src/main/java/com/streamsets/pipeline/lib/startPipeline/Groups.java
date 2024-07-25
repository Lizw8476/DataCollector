package com.streamsets.pipeline.lib.startPipeline;

import com.streamsets.pipeline.api.Label;

public enum Groups implements Label {
   PIPELINE("Pipeline"),
   CREDENTIALS("Credentials"),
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
      return new Groups[]{PIPELINE, CREDENTIALS, TLS};
   }
}
