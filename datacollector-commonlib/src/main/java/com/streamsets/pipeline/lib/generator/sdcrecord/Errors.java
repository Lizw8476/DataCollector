package com.streamsets.pipeline.lib.generator.sdcrecord;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   SDC_GENERATOR_00("Record '{}' cannot convert the field '{}' value to string"),
   SDC_GENERATOR_01("Error writing header to stream, reason {}");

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
      return new Errors[]{SDC_GENERATOR_00, SDC_GENERATOR_01};
   }
}
