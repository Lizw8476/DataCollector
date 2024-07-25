package com.streamsets.pipeline.stage.processor.kv.redis;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   REDIS_LOOKUP_01("Failed to connect to Redis on '{}' : {}'"),
   REDIS_LOOKUP_02("Failed to parse URI '{}' : {}"),
   REDIS_LOOKUP_03("Failed to operate against a key '{}' : {}"),
   REDIS_LOOKUP_04("Unsupported operation type '{}' found in record {}"),
   LOOKUP_01("Failed to evaluate expression: '{}'"),
   LOOKUP_02("Failed to fetch values for batch: '{}'");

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
      return new Errors[]{REDIS_LOOKUP_01, REDIS_LOOKUP_02, REDIS_LOOKUP_03, REDIS_LOOKUP_04, LOOKUP_01, LOOKUP_02};
   }
}
