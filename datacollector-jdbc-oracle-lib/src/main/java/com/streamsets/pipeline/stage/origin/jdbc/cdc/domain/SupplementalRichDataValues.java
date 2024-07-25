package com.streamsets.pipeline.stage.origin.jdbc.cdc.domain;

import com.streamsets.pipeline.api.Label;

public enum SupplementalRichDataValues implements Label {
   EXTENDED("In Extended Body"),
   BODY("In Body"),
   HEADER("In Header"),
   OMIT("Omit");

   private final String label;

   private SupplementalRichDataValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static SupplementalRichDataValues[] $values() {
      return new SupplementalRichDataValues[]{EXTENDED, BODY, HEADER, OMIT};
   }

   public static final class Name {
      public static final String EXTENDED = "EXTENDED";
      public static final String BODY = "BODY";
      public static final String HEADER = "HEADER";
      public static final String OMIT = "OMIT";
   }
}
