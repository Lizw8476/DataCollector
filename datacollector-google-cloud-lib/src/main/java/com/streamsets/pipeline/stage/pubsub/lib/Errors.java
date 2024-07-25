package com.streamsets.pipeline.stage.pubsub.lib;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   PUBSUB_02("Pipeline force stopped while waiting for pending messages."),
   PUBSUB_03("Supplied credentials do not have permission to access the specified subscription."),
   PUBSUB_04("Error validating permissions: '{}'"),
   PUBSUB_05("Failed to parse message: '{}'"),
   PUBSUB_06("Error serializing record: '{}'"),
   PUBSUB_07("Failed to create publisher for topic '{}' due to: '{}'"),
   PUBSUB_08("Error publishing message: '{}'"),
   PUBSUB_09("Invalid Limit Exceeded Behaviour value: '{}'"),
   PUBSUB_10("Batch size greater than maximal batch size allowed in sdc.properties, maxBatchSize: {}");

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
      return new Errors[]{PUBSUB_02, PUBSUB_03, PUBSUB_04, PUBSUB_05, PUBSUB_06, PUBSUB_07, PUBSUB_08, PUBSUB_09, PUBSUB_10};
   }
}
