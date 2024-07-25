package com.streamsets.pipeline.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum CsvHeader implements Label {
   WITH_HEADER("With Header Line"),
   IGNORE_HEADER("Ignore Header Line"),
   NO_HEADER("No Header Line");

   private final String label;

   private CsvHeader(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static CsvHeader[] $values() {
      return new CsvHeader[]{WITH_HEADER, IGNORE_HEADER, NO_HEADER};
   }
}
