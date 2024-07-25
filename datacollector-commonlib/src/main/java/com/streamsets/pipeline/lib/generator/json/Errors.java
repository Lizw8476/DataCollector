package com.streamsets.pipeline.lib.generator.json;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   JSON_GENERATOR_00("Record '{}' root field should be List instead of '{}'"),
   JSON_GENERATOR_01("Record Field of type FileRef is unsupported for JSON serialization");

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
      return new Errors[]{JSON_GENERATOR_00, JSON_GENERATOR_01};
   }
}
