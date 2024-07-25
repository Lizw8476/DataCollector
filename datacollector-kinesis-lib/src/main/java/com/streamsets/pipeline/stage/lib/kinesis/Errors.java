package com.streamsets.pipeline.stage.lib.kinesis;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   KINESIS_00("Failed to put record: {}"),
   KINESIS_01("Specified stream name is not available. Ensure you've specified the correct AWS Region. Cause: {}"),
   KINESIS_02("Unsupported partition strategy: '{}'"),
   KINESIS_03("Failed to parse incoming Kinesis record w/ sequence number: {}"),
   KINESIS_04("Error completing batch"),
   KINESIS_05("Failed to serialize record: '{}' - {}"),
   KINESIS_06("Error evaluating the partition expression '{}' for record '{}': {}"),
   KINESIS_07("Error JSON Content - JSON array of objects not supported for Firehose Target"),
   KINESIS_08("Serialized record is {} bytes, which is larger than the allowed 1MB"),
   KINESIS_09("Endpoint cannot be empty"),
   KINESIS_10("Error fetching preview data: '{}'"),
   KINESIS_11("Unable to delete DynamoDB table '{}'. Please verify that you have sufficient privileges"),
   KINESIS_12("Can't resolve credentials: {}"),
   KINESIS_13("Lease table '{}' already exists"),
   KINESIS_14("Provisioned throughput capacity exceeded when creating lease table '{}'"),
   KINESIS_15("Error while creating lease table: '{}'"),
   KINESIS_16("Throttle limit exceeded, ThrottleException caught while checkpointing offset"),
   KINESIS_17("Unknown error occurred while processing records, some data might not have been read: {}"),
   KINESIS_18("Batch size greater than maximal batch size allowed in sdc.properties, maxBatchSize: {}"),
   KINESIS_19("Endpoint is invalid or doesn't include region"),
   KINESIS_20("Firehose data stream: '{}' is not yet ready"),
   KINESIS_21("Firehose data stream: '{}' doesn't exist, error: '{}'"),
   KINESIS_22("Connecting to Firehose Data Stream failed due to: '{}'"),
   KINESIS_23("Can't resolve credentials with additional configuration: {}"),
   KINESIS_24("Invalid setting for '{}' property"),
   KINESIS_25("Invalid format for the setting value, at '{}' property"),
   KINESIS_26("{} endpoint cannot be empty if use different connection for {} is selected");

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
      return new Errors[]{KINESIS_00, KINESIS_01, KINESIS_02, KINESIS_03, KINESIS_04, KINESIS_05, KINESIS_06, KINESIS_07, KINESIS_08, KINESIS_09, KINESIS_10, KINESIS_11, KINESIS_12, KINESIS_13, KINESIS_14, KINESIS_15, KINESIS_16, KINESIS_17, KINESIS_18, KINESIS_19, KINESIS_20, KINESIS_21, KINESIS_22, KINESIS_23, KINESIS_24, KINESIS_25, KINESIS_26};
   }
}
