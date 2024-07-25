package com.streamsets.pipeline.stage.origin.s3;

import com.streamsets.pipeline.api.Label;

public enum ObjectOrdering implements Label {
   TIMESTAMP("Last Modified Timestamp"),
   LEXICOGRAPHICAL("Lexicographically Ascending Key Names");

   private final String label;

   private ObjectOrdering(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static ObjectOrdering[] $values() {
      return new ObjectOrdering[]{TIMESTAMP, LEXICOGRAPHICAL};
   }
}
