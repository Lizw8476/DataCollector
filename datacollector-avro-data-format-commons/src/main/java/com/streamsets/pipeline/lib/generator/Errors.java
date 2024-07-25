package com.streamsets.pipeline.lib.generator;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   DATA_GENERATOR_00("Cannot open file '{}'"),
   DATA_GENERATOR_01("Error creating data generator: '{}'");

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
      return new Errors[]{DATA_GENERATOR_00, DATA_GENERATOR_01};
   }
}
