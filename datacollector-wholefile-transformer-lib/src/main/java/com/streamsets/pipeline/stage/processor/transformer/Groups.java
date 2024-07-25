package com.streamsets.pipeline.stage.processor.transformer;

import com.streamsets.pipeline.api.Label;

public enum Groups implements Label {
   JOB("Job"),
   AVRO_PARQUET("Avro to Parquet");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{JOB, AVRO_PARQUET};
   }
}
