package com.streamsets.pipeline.stage.destination.redis;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   REDIS_01("Failed to connect to Redis on '{}' : {}'"),
   REDIS_02("Failed to parse URI '{}' : {}"),
   REDIS_03("Failed to operate '{}' operation against a key '{}' : '{}'"),
   REDIS_04("Unsupported operation type '{}' found in record {}"),
   REDIS_05("Unsupported data type '{}'"),
   REDIS_06("Failed to publish"),
   REDIS_07("Unsupported '{}' : '{}' found in record {}"),
   REDIS_08("Error while writing records to redis"),
   REDIS_09("Delete error. Key cannot not be null or empty.");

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
      return new Errors[]{REDIS_01, REDIS_02, REDIS_03, REDIS_04, REDIS_05, REDIS_06, REDIS_07, REDIS_08, REDIS_09};
   }
}
