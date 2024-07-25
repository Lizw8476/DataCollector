package com.streamsets.pipeline.stage.origin.redis;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   REDIS_01("Failed to create Redis client: {}. {}"),
   REDIS_02("Failed to subscribe channel: {}. {}"),
   REDIS_03("Cannot parse record from message '{}': {}"),
   REDIS_04("Missing Channels or Pattern"),
   REDIS_05("Timed out while trying to connect to {}"),
   REDIS_06("Batch size greater than maximal batch size allowed in sdc.properties, maxBatchSize: {}");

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
      return new Errors[]{REDIS_01, REDIS_02, REDIS_03, REDIS_04, REDIS_05, REDIS_06};
   }
}
