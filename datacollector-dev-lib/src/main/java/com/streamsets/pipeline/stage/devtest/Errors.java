package com.streamsets.pipeline.stage.devtest;

import com.streamsets.pipeline.api.ErrorCode;

public enum Errors implements ErrorCode {
   DEV_001("Execution error:  {}"),
   DEV_002("Raw Data cannot be empty");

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
      return new Errors[]{DEV_001, DEV_002};
   }
}
