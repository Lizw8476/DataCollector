package com.streamsets.pipeline.stage.processor.schemagen.config;

import com.streamsets.pipeline.api.Label;

public enum Groups implements Label {
   SCHEMA("Schema"),
   AVRO("Avro"),
   PARQUET("Parquet"),
   TYPES("Types"),
   ADVANCED("Advanced");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{SCHEMA, AVRO, PARQUET, TYPES, ADVANCED};
   }
}
