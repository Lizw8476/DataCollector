package com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions;

import com.streamsets.pipeline.api.Label;

public enum BigQueryFileFormat implements Label {
   CSV("Delimited"),
   JSON("JSON"),
   AVRO("Avro"),
   PARQUET("Parquet");

   private final String label;

   private BigQueryFileFormat(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static BigQueryFileFormat[] $values() {
      return new BigQueryFileFormat[]{CSV, JSON, AVRO, PARQUET};
   }
}
