package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector;

import com.streamsets.pipeline.api.Label;

public enum MergerTask implements Label {
   INTERPRET("Interpret");

   private final String label;

   private MergerTask(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static MergerTask[] $values() {
      return new MergerTask[]{INTERPRET};
   }
}
