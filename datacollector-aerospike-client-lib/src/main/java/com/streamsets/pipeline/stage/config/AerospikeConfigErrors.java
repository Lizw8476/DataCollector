package com.streamsets.pipeline.stage.config;

import com.streamsets.pipeline.api.ErrorCode;

public enum AerospikeConfigErrors implements ErrorCode {
   AEROSPIKE_00("Unable to connect to Aerospike: {}"),
   AEROSPIKE_01("When external authentication is configured, TLS should be enabled."),
   AEROSPIKE_02("Error writing batch to Aerospike. Result code: {}"),
   AEROSPIKE_03("Unable to connect to Node as it is inactive: {}"),
   AEROSPIKE_04("Timeout trying to connect to Aerospike: {}"),
   AEROSPIKE_05("Node in Backoff mode due to excessive number of errors: {}"),
   AEROSPIKE_06("Batch write record failed: {}"),
   AEROSPIKE_07("Invalid namespace: {}"),
   AEROSPIKE_08("Error serializing java object: {}"),
   AEROSPIKE_09("Aerospike request has timed out before completing: {}"),
   AEROSPIKE_10("Aerospike client error: {}"),
   AEROSPIKE_11("Error occurred while performing aerospike operation: {}"),
   AEROSPIKE_12("Some operations in the batch were not successful. ({}/{} records in the batch failed)"),
   AEROSPIKE_13("Can not get empty collection from Value of type: {}"),
   AEROSPIKE_14("Can not merge map bins if Exists Record policy is not UPDATE or UPDATE_ONLY"),
   AEROSPIKE_15("Can not append list bins if Exists Record policy is not UPDATE or UPDATE_ONLY"),
   AEROSPIKE_16("Aerospike Key of type {} is not supported"),
   AEROSPIKE_17("Aerospike Client Error creating Key");

   private final String msg;

   private AerospikeConfigErrors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static AerospikeConfigErrors[] $values() {
      return new AerospikeConfigErrors[]{AEROSPIKE_00, AEROSPIKE_01, AEROSPIKE_02, AEROSPIKE_03, AEROSPIKE_04, AEROSPIKE_05, AEROSPIKE_06, AEROSPIKE_07, AEROSPIKE_08, AEROSPIKE_09, AEROSPIKE_10, AEROSPIKE_11, AEROSPIKE_12, AEROSPIKE_13, AEROSPIKE_14, AEROSPIKE_15, AEROSPIKE_16, AEROSPIKE_17};
   }
}
