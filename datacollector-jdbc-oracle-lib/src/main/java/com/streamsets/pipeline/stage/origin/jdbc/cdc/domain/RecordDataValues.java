package com.streamsets.pipeline.stage.origin.jdbc.cdc.domain;

import com.streamsets.pipeline.api.Label;

public enum RecordDataValues implements Label {
   BODY("In Body"),
   OMIT("Omit");

   private final String label;

   private RecordDataValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static RecordDataValues[] $values() {
      return new RecordDataValues[]{BODY, OMIT};
   }

   public static final class Name {
      public static final String BODY = "BODY";
      public static final String OMIT = "OMIT";
   }
}
