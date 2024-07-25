package com.streamsets.pipeline.stage.common;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum MultipleValuesBehavior implements Label {
   FIRST_ONLY("First value only"),
   ALL_AS_LIST("All values as a list"),
   SPLIT_INTO_MULTIPLE_RECORDS("Split into multiple records");

   public static final MultipleValuesBehavior DEFAULT = FIRST_ONLY;
   private final String label;

   private MultipleValuesBehavior(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static MultipleValuesBehavior[] $values() {
      return new MultipleValuesBehavior[]{FIRST_ONLY, ALL_AS_LIST, SPLIT_INTO_MULTIPLE_RECORDS};
   }
}
