package com.streamsets.pipeline.stage.processor.jsonparser;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   JSONP_00("JSON field '{}' does not exist in record '{}'. Cannot parse the field."),
   JSONP_01("JSON field '{}' in record '{}' is set to NULL. Cannot parse the field."),
   JSONP_03("Cannot parse the JSON field '{}' for record '{}': {}");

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
      return new Errors[]{JSONP_00, JSONP_01, JSONP_03};
   }
}
