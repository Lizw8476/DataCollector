package com.streamsets.pipeline.common;

import com.streamsets.pipeline.api.ErrorCode;

public enum Errors implements ErrorCode {
   REDIS_00("URI protocol is incorrect. Verify your configuration is correct: '{}'"),
   REDIS_01("Could not connect to Redis due to error: '{}' : '{}'");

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
      return new Errors[]{REDIS_00, REDIS_01};
   }
}
