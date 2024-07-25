package com.streamsets.pipeline.stage.processor.transformer;

import com.streamsets.pipeline.api.Label;

public enum JobType implements Label {
   AVRO_PARQUET("Convert Avro to Parquet");

   private final String label;

   private JobType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static JobType[] $values() {
      return new JobType[]{AVRO_PARQUET};
   }
}
