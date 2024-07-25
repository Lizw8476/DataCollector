package com.streamsets.pipeline.stage.executor.finishpipeline;

import com.streamsets.pipeline.api.Label;

public enum Groups implements Label {
   FINISHER("Finisher");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{FINISHER};
   }
}
