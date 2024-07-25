package com.streamsets.pipeline.lib.generator.binary;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   BINARY_GENERATOR_00("Record '{}' cannot convert field path '{}' value to byte[]"),
   BINARY_GENERATOR_01("Error writing Record '{}' to output stream, reason : '{}'");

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
      return new Errors[]{BINARY_GENERATOR_00, BINARY_GENERATOR_01};
   }
}
