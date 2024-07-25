package com.streamsets.pipeline.stage.processor.mleap;

import com.streamsets.pipeline.api.ErrorCode;

public enum Errors implements ErrorCode {
   MLEAP_00("Error loading MLeap model : {}"),
   MLEAP_01("MLeap Input field names '{}' is missing"),
   MLEAP_02("The MLeap Evaluator must include at least one model output field"),
   MLEAP_03("Invalid model output fields: {}"),
   MLEAP_04("Field '{}' does not exist in record '{}'."),
   MLEAP_05("Unable to transform records using MLeap transform, reason : {}"),
   MLEAP_06("Unsupported data type for field: {}, value: {}");

   private final String message;

   private Errors(String message) {
      this.message = message;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.message;
   }

   // $FF: synthetic method
   private static Errors[] $values() {
      return new Errors[]{MLEAP_00, MLEAP_01, MLEAP_02, MLEAP_03, MLEAP_04, MLEAP_05, MLEAP_06};
   }
}
