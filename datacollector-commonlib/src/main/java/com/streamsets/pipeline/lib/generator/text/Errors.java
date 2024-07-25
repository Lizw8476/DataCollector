package com.streamsets.pipeline.lib.generator.text;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   TEXT_GENERATOR_00("Record '{}' cannot convert field path '{}' value to string"),
   TEXT_GENERATOR_01("Record '{}' is missing field {}");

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
      return new Errors[]{TEXT_GENERATOR_00, TEXT_GENERATOR_01};
   }
}
