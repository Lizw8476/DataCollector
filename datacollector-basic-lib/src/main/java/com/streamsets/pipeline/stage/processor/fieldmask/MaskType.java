package com.streamsets.pipeline.stage.processor.fieldmask;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum MaskType implements Label {
   FIXED_LENGTH("Fixed length"),
   VARIABLE_LENGTH("Variable length"),
   CUSTOM("Custom"),
   REGEX("Regular Expression");

   private final String label;

   private MaskType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static MaskType[] $values() {
      return new MaskType[]{FIXED_LENGTH, VARIABLE_LENGTH, CUSTOM, REGEX};
   }
}
