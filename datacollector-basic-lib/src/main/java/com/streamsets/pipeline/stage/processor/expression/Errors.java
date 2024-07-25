package com.streamsets.pipeline.stage.processor.expression;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   EXPR_00("Invalid expression '{}': {}"),
   EXPR_01("Invalid constant '{}': {}"),
   EXPR_02("Record '{}' cannot set value in field '{}'"),
   EXPR_03("Cannot evaluate expression '{}' for record '{}': {}"),
   EXPR_04("Record '{}' cannot set value in field '{}'. Reason : {}"),
   EXPR_05("Record '{}' does not contain a field with path '{}', for setting an '{}' attribute with expression: {}");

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
      return new Errors[]{EXPR_00, EXPR_01, EXPR_02, EXPR_03, EXPR_04, EXPR_05};
   }
}
