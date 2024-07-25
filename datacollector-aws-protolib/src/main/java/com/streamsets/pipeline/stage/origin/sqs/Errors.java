package com.streamsets.pipeline.stage.origin.sqs;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   SQS_01("Endpoint must be specified if region is OTHER"),
   SQS_02("No queues with name prefix {} found"),
   SQS_03("Internal error checking worker status: {}"),
   SQS_04("Recoverable data parser error when parsing record; continuing: {}"),
   SQS_05("Error attempting to build data parser: {}"),
   SQS_06("Internal error running SQS source: {}"),
   SQS_07("Error attempting to parse record in SQS source: {}"),
   SQS_08("Error attempting to delete (commit) messages with IDs {} in queue {}: {}"),
   SQS_09("No queue URLs found for any configured prefixes"),
   SQS_10("Error initilizing AWS client proxy: {}"),
   SQS_11("Error initilizing AWS client credentials: {}"),
   SQS_12("Batch size greater than maximal batch size allowed in sdc.properties, maxBatchSize: {}"),
   SQS_13("Error reading from queue: {} error: {}"),
   SQS_14("Error verifying Amazon SQS connection when listing queues: {}");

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
      return new Errors[]{SQS_01, SQS_02, SQS_03, SQS_04, SQS_05, SQS_06, SQS_07, SQS_08, SQS_09, SQS_10, SQS_11, SQS_12, SQS_13, SQS_14};
   }
}
