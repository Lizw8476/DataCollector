package com.streamsets.pipeline.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum ExcelHeader implements Label {
   WITH_HEADER("With Header Line"),
   IGNORE_HEADER("Ignore Header Line"),
   NO_HEADER("No Header Line");

   private final String label;

   private ExcelHeader(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static ExcelHeader[] $values() {
      return new ExcelHeader[]{WITH_HEADER, IGNORE_HEADER, NO_HEADER};
   }
}
