package com.streamsets.pipeline.stage.destination.snowflake;

import com.streamsets.pipeline.api.Label;

public enum DataFormat implements Label {
   AVRO("Avro"),
   CSV("CSV"),
   JSON("JSON"),
   ORC("ORC"),
   PARQUET("Parquet"),
   XML("XML"),
   EXISTING("Use custom Snowflake file format");

   private final String label;

   private DataFormat(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static DataFormat[] $values() {
      return new DataFormat[]{AVRO, CSV, JSON, ORC, PARQUET, XML, EXISTING};
   }
}
