package com.streamsets.pipeline.stage.processor.fieldorder.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum OutputType implements Label {
   LIST("List"),
   LIST_MAP("List Map");

   private String label;

   private OutputType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static OutputType[] $values() {
      return new OutputType[]{LIST, LIST_MAP};
   }
}
