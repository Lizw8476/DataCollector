package com.streamsets.pipeline.stage.processor.jsongenerator;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   JSON_00("Field '{}' does not exist in record '{}'. Cannot serialize the field."),
   JSON_01("Field '{}' is set to NULL. Cannot serialize the field."),
   JSON_02("Field '{}' is a '{}' but must be a MAP, LIST_MAP, or LIST. Cannot serialize the field."),
   JSON_03("Failed to serialize field: '{}'");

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
      return new Errors[]{JSON_00, JSON_01, JSON_02, JSON_03};
   }
}
