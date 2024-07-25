package com.streamsets.stage.config.data.fileformat;

import com.streamsets.pipeline.api.Label;

public enum FileFormat implements Label {
   CSV("CSV"),
   JSON("JSON"),
   AVRO("Avro"),
   ORC("ORC"),
   PARQUET("Parquet"),
   XML("XML");

   private final String label;

   private FileFormat(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static FileFormat[] $values() {
      return new FileFormat[]{CSV, JSON, AVRO, ORC, PARQUET, XML};
   }
}
