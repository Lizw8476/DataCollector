package com.streamsets.pipeline.stage.processor.aggregation;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   AGGREGATIONS("Aggregations"),
   EVENTS("Events");

   String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{AGGREGATIONS, EVENTS};
   }
}
