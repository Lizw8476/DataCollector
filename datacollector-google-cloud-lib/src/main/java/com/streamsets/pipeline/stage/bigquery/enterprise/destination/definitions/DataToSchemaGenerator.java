package com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions;

import com.streamsets.pipeline.api.Label;

public enum DataToSchemaGenerator implements Label {
   SDC("Data Collector"),
   BIGQUERY("BigQuery");

   private final String label;

   private DataToSchemaGenerator(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static DataToSchemaGenerator[] $values() {
      return new DataToSchemaGenerator[]{SDC, BIGQUERY};
   }
}
