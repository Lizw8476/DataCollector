package com.streamsets.pipeline.stage.processor.mapper;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   FIELD_MAPPER_01("Invalid constant '{}': {}"),
   INVALID_EVALUATED_FIELD_PATH_02("Invalid evaluated field path [{}] for [{}]"),
   EXPRESSION_EVALUATION_FAILURE_03("Failure during an expression evaluation [{}] for [{}]: {}"),
   INVALID_EXPRESSION_04("Invalid expression [{}]: {}");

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
      return new Errors[]{FIELD_MAPPER_01, INVALID_EVALUATED_FIELD_PATH_02, EXPRESSION_EVALUATION_FAILURE_03, INVALID_EXPRESSION_04};
   }
}
