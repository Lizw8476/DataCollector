package com.streamsets.pipeline.stage.processor.tensorflow;

import com.streamsets.pipeline.api.ErrorCode;

public enum Errors implements ErrorCode {
   TENSOR_FLOW_01("Model Path cannot be empty : {}"),
   TENSOR_FLOW_02("Error loading saved model : {}"),
   TENSOR_FLOW_03("The record '{}' does not include the field '{}'.");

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
      return new Errors[]{TENSOR_FLOW_01, TENSOR_FLOW_02, TENSOR_FLOW_03};
   }
}
