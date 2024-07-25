package com.streamsets.pipeline.stage.processor.fieldrenamer;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   FIELD_RENAMER_00("Record '{}' does not contain fields '{}'"),
   FIELD_RENAMER_01("Target Fields '{}' cannot be overwritten for record '{}'"),
   FIELD_RENAMER_02("Invalid From Field Expression : {}"),
   FIELD_RENAMER_03("Same fields matched by multiple expressions. {} "),
   FIELD_RENAMER_04("Cannot set value in field '{}'. Reason : {}"),
   FIELD_RENAMER_05("Cache exception '{}'");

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
      return new Errors[]{FIELD_RENAMER_00, FIELD_RENAMER_01, FIELD_RENAMER_02, FIELD_RENAMER_03, FIELD_RENAMER_04, FIELD_RENAMER_05};
   }
}
