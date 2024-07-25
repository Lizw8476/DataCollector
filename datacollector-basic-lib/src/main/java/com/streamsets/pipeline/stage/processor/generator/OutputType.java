package com.streamsets.pipeline.stage.processor.generator;

import com.streamsets.pipeline.api.Label;

public enum OutputType implements Label {
   BYTE_ARRAY("Byte array"),
   STRING("String");

   private final String label;

   private OutputType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static OutputType[] $values() {
      return new OutputType[]{BYTE_ARRAY, STRING};
   }
}
