package com.streamsets.pipeline.stage.origin.jdbc.cdc.domain;

import com.streamsets.pipeline.api.Label;

public enum LargeDataTypesValues implements Label {
   BLOB("BLOB", "bytes"),
   CLOB("CLOB", "characters");

   private final String label;
   private final String unit;

   private LargeDataTypesValues(String label, String unit) {
      this.label = label;
      this.unit = unit;
   }

   public String getLabel() {
      return this.label;
   }

   public String getUnit() {
      return this.unit;
   }

   // $FF: synthetic method
   private static LargeDataTypesValues[] $values() {
      return new LargeDataTypesValues[]{BLOB, CLOB};
   }
}
