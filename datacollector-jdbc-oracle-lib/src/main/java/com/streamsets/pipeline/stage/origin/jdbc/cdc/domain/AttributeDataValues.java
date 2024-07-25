package com.streamsets.pipeline.stage.origin.jdbc.cdc.domain;

import com.streamsets.pipeline.api.Label;

public enum AttributeDataValues implements Label {
   BOTH("In Header and Body"),
   BODY("In Body"),
   HEADER("In Header"),
   OMIT("Omit");

   private final String label;

   private AttributeDataValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static AttributeDataValues[] $values() {
      return new AttributeDataValues[]{BOTH, BODY, HEADER, OMIT};
   }
}
