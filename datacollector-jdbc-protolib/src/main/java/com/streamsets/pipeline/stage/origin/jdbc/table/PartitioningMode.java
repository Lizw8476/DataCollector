package com.streamsets.pipeline.stage.origin.jdbc.table;

import com.streamsets.pipeline.api.Label;

public enum PartitioningMode implements Label {
   DISABLED("Off"),
   BEST_EFFORT("On (Best Effort)"),
   REQUIRED("On (Required)");

   private final String label;

   private PartitioningMode(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static PartitioningMode[] $values() {
      return new PartitioningMode[]{DISABLED, BEST_EFFORT, REQUIRED};
   }
}
