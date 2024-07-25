package com.streamsets.pipeline.stage.processor.splitter;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   SPLITTER_00("Define at least one new split fields"),
   SPLITTER_01("Field cannot split. The record '{}' does not include the field '{}'."),
   SPLITTER_02("The record '{}' does not have enough splits"),
   SPLITTER_03("Field Path at index '{}' cannot be empty"),
   SPLITTER_04("Field '{}' cannot be split because it is of type '{}'"),
   SPLITTER_05("Cannot set field '{}' for record '{}', reason : {}");

   private final String msg;

   private Errors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static Errors[] $values() {
      return new Errors[]{SPLITTER_00, SPLITTER_01, SPLITTER_02, SPLITTER_03, SPLITTER_04, SPLITTER_05};
   }
}
