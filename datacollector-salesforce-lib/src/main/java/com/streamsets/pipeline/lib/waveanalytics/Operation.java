package com.streamsets.pipeline.lib.waveanalytics;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Operation implements Label {
   APPEND("Append"),
   DELETE("Delete"),
   OVERWRITE("Overwrite"),
   UPSERT("Upsert");

   private String label;

   private Operation(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Operation[] $values() {
      return new Operation[]{APPEND, DELETE, OVERWRITE, UPSERT};
   }
}
