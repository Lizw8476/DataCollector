package com.streamsets.pipeline.stage.processor.kv;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   LOOKUP_01("Failed to evaluate expression: '{}'"),
   LOOKUP_02("Failed to fetch values for batch: '{}'"),
   LOOKUP_03("Empty static store values");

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
      return new Errors[]{LOOKUP_01, LOOKUP_02, LOOKUP_03};
   }
}
