package com.streamsets.pipeline.stage.processor.fieldvaluereplacer;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   VALUE_REPLACER_00("Failed to convert value '{}' to type '{}': {}"),
   VALUE_REPLACER_01("Record '{}' does not contain fields '{}'"),
   VALUE_REPLACER_02("Cannot Conditionally Replace Data Type {}"),
   VALUE_REPLACER_03("Cannot convert String value to type {} in field {}"),
   VALUE_REPLACER_04("Literal value required for < = > operands"),
   VALUE_REPLACER_05("Replacement value required"),
   VALUE_REPLACER_06("Error in evaluating condition {}. Reason : {}"),
   VALUE_REPLACER_07("Error in evaluating field expression {}. Reason : {}");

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
      return new Errors[]{VALUE_REPLACER_00, VALUE_REPLACER_01, VALUE_REPLACER_02, VALUE_REPLACER_03, VALUE_REPLACER_04, VALUE_REPLACER_05, VALUE_REPLACER_06, VALUE_REPLACER_07};
   }
}
