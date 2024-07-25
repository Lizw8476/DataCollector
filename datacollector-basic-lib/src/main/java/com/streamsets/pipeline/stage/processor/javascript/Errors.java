package com.streamsets.pipeline.stage.processor.javascript;

import com.streamsets.pipeline.api.ErrorCode;

public enum Errors implements ErrorCode {
   JAVASCRIPT_00("Unsupported Java version {}");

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
      return new Errors[]{JAVASCRIPT_00};
   }
}
