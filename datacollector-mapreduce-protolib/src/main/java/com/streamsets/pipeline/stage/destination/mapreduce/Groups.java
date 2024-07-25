package com.streamsets.pipeline.stage.destination.mapreduce;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   MAPREDUCE("MapReduce"),
   JOB("Job"),
   AVRO_CONVERSION("Avro Conversion"),
   AVRO_PARQUET("Avro to Parquet"),
   AVRO_ORC("Avro to ORC");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{MAPREDUCE, JOB, AVRO_CONVERSION, AVRO_PARQUET, AVRO_ORC};
   }
}
