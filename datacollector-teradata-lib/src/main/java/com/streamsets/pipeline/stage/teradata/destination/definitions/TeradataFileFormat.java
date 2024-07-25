package com.streamsets.pipeline.stage.teradata.destination.definitions;

import com.streamsets.pipeline.api.Label;

public enum TeradataFileFormat implements Label {
   CSV("Delimited"),
   PARQUET("Parquet");

   private final String label;

   private TeradataFileFormat(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static TeradataFileFormat[] $values() {
      return new TeradataFileFormat[]{CSV, PARQUET};
   }
}
