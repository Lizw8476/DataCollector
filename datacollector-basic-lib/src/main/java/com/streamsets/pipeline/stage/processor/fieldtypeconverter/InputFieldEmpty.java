package com.streamsets.pipeline.stage.processor.fieldtypeconverter;

import com.streamsets.pipeline.api.Label;

public enum InputFieldEmpty implements Label {
   IGNORE("Do not convert"),
   DELETE("Remove field"),
   NULL("Set as null"),
   ERROR("Send to error");

   private String label;

   private InputFieldEmpty(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static InputFieldEmpty[] $values() {
      return new InputFieldEmpty[]{IGNORE, DELETE, NULL, ERROR};
   }
}
