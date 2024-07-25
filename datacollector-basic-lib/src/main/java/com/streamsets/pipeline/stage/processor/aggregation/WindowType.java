package com.streamsets.pipeline.stage.processor.aggregation;

import com.streamsets.pipeline.api.Label;

public enum WindowType implements Label {
   ROLLING("Rolling"),
   SLIDING("Sliding");

   private final String label;

   private WindowType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   public String toString() {
      return this.name().toLowerCase();
   }

   // $FF: synthetic method
   private static WindowType[] $values() {
      return new WindowType[]{ROLLING, SLIDING};
   }
}
