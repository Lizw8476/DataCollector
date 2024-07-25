package com.streamsets.pipeline.stage.processor.mapper;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum OperateOn implements Label {
   FIELD_PATHS("Field Paths"),
   FIELD_NAMES("Field Names"),
   FIELD_VALUES("Field Values");

   private final String label;

   private OperateOn(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static OperateOn[] $values() {
      return new OperateOn[]{FIELD_PATHS, FIELD_NAMES, FIELD_VALUES};
   }
}
