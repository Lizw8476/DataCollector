package com.streamsets.pipeline.stage.processor.logparser;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   LOGP_00("Field '{}' does not exist in record '{}'. Cannot parse the field."),
   LOGP_01("Field '{}' in record '{}' is set to NULL. Cannot parse the field."),
   LOGP_02("Cannot pass the parsed Log line to field '{}' for record '{}'. Field does not exist."),
   LOGP_03("Cannot parse the Log line field '{}' for record '{}': {}"),
   LOGP_04("Cannot create the parser factory: '{}'");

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
      return new Errors[]{LOGP_00, LOGP_01, LOGP_02, LOGP_03, LOGP_04};
   }
}
