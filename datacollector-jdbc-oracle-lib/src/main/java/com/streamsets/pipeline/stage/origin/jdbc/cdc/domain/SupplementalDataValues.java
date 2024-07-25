package com.streamsets.pipeline.stage.origin.jdbc.cdc.domain;

import com.streamsets.pipeline.api.Label;

public enum SupplementalDataValues implements Label {
   BODY("In Body"),
   HEADER("In Header"),
   OMIT("Omit");

   private final String label;

   private SupplementalDataValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static SupplementalDataValues[] $values() {
      return new SupplementalDataValues[]{BODY, HEADER, OMIT};
   }

   public static final class Name {
      public static final String BODY = "BODY";
      public static final String HEADER = "HEADER";
      public static final String OMIT = "OMIT";
   }
}
