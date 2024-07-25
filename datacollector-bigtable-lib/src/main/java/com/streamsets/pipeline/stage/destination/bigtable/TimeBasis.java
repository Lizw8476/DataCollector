package com.streamsets.pipeline.stage.destination.bigtable;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum TimeBasis implements Label {
   PIPELINE_START("Pipeline start time"),
   BATCH_START("Batch start time"),
   SYSTEM_TIME("System time for each record"),
   FROM_RECORD("Use long value from a field in this record");

   private final String label;

   private TimeBasis(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static TimeBasis[] $values() {
      return new TimeBasis[]{PIPELINE_START, BATCH_START, SYSTEM_TIME, FROM_RECORD};
   }
}
