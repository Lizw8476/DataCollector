package com.streamsets.pipeline.stage.executor.finishpipeline;

import com.streamsets.pipeline.api.ErrorCode;

public enum Errors implements ErrorCode {
   PIPELINE_FINISHER_001("Unsatisfied stage condition: The record is not an event"),
   PIPELINE_FINISHER_002("Unsatisfied stage condition: The event is not of type '{}'");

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
      return new Errors[]{PIPELINE_FINISHER_001, PIPELINE_FINISHER_002};
   }
}
