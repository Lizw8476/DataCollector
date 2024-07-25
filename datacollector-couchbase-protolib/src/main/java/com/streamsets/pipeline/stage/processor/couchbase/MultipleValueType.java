package com.streamsets.pipeline.stage.processor.couchbase;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum MultipleValueType implements Label {
   FIRST("First value only"),
   MULTI("Split into multiple records");

   private final String label;

   private MultipleValueType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static MultipleValueType[] $values() {
      return new MultipleValueType[]{FIRST, MULTI};
   }
}
