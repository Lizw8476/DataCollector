package com.streamsets.pipeline.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum CsvParser implements Label {
   UNIVOCITY("Univocity - faster but less powerful"),
   LEGACY_PARSER("Apache Commons - slower but more powerful");

   private final String label;

   private CsvParser(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static CsvParser[] $values() {
      return new CsvParser[]{UNIVOCITY, LEGACY_PARSER};
   }
}
