package com.streamsets.pipeline.stage.processor.fieldflattener;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum FlattenType implements Label {
   ENTIRE_RECORD("Flatten entire record"),
   SPECIFIC_FIELDS("Flatten specific fields");

   private String label;

   private FlattenType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static FlattenType[] $values() {
      return new FlattenType[]{ENTIRE_RECORD, SPECIFIC_FIELDS};
   }
}
