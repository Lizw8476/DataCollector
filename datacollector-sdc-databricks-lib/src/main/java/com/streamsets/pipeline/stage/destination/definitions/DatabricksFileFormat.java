package com.streamsets.pipeline.stage.destination.definitions;

import com.streamsets.pipeline.api.Label;

public enum DatabricksFileFormat implements Label {
   CSV("Delimited"),
   AVRO("Avro"),
   PARQUET("Parquet");

   private final String label;

   private DatabricksFileFormat(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static DatabricksFileFormat[] $values() {
      return new DatabricksFileFormat[]{CSV, AVRO, PARQUET};
   }
}
