package com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions;

import com.streamsets.pipeline.api.Label;

public enum PartitionType implements Label {
   DATE("Date"),
   DATETIME("Datetime"),
   TIMESTAMP("Timestamp"),
   INTEGER("Integer"),
   INGESTION("Ingestion");

   private final String label;

   private PartitionType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static PartitionType[] $values() {
      return new PartitionType[]{DATE, DATETIME, TIMESTAMP, INTEGER, INGESTION};
   }
}
