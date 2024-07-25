package com.streamsets.pipeline.stage.common.mongodb;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   MONGODB_00("Failed to create MongoClientURI: {}"),
   MONGODB_01("Failed to create MongoClient: {}"),
   MONGODB_02("Failed to get database: '{}'. {}"),
   MONGODB_03("Failed to get collection: '{}'. {}"),
   MONGODB_04("Collection isn't tailable because '{}' is not a capped collection."),
   MONGODB_05("Offset Field '{}' must be an instance of {}"),
   MONGODB_06("Error retrieving documents from collection: '{}'. {}"),
   MONGODB_07("Failed to get <host:port> for '{}'"),
   MONGODB_08("Failed to parse port: '{}'"),
   MONGODB_09("Unknown host: '{}'"),
   MONGODB_10("Failed to parse entry: {}"),
   MONGODB_11("Offset tracking field: '{}' missing from document: '{}'"),
   MONGODB_12("Error writing to database: {}"),
   MONGODB_13("Error serializing record '{}': {}"),
   MONGODB_14("Unsupported operation type '{}' found in record {}"),
   MONGODB_15("Operation type (insert, update or delete) is not specified in the header for record {}"),
   MONGODB_16("Record {} does not contain the expected unique key field {}"),
   MONGODB_17("Error writing records to Mongo : {}"),
   MONGODB_18("Operation '{}' requires unique key to be configured"),
   MONGODB_19("Initial Offset is required when the offset field is ObjectId type"),
   MONGODB_20("Unknown Offset type : {}"),
   MONGODB_21("Error parsing {} to Date"),
   MONGODB_22("Internal Error: trying to get a MongoCollection when MongoClient is null. Check for issues before calling {}"),
   MONGODB_30("Oplog Document Missing the follow mandatory fields '{}'"),
   MONGODB_31("Oplog Offset Invalid, Cannot parse offset '{}', offset should be of the form 'time_t::ordinal'. Reason {}"),
   MONGODB_32("Invalid Initial Offset Value for '{}', should be greater than -1 if '{}' is not -1"),
   MONGODB_33("Invalid Oplog Collection Name '{}', Oplog collection should start with 'oplog.'"),
   MONGODB_34("Can't create credential object: {}"),
   MONGODB_40("No results for query: '{}'"),
   MONGODB_41("Missing filters: SDC Field to Document Field Mapping needs to be provided."),
   MONGODB_42("Record does not contain values to perform lookup"),
   MONGODB_43("Batch size greater than maximal batch size allowed in sdc.properties, maxBatchSize: {}");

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
      return new Errors[]{MONGODB_00, MONGODB_01, MONGODB_02, MONGODB_03, MONGODB_04, MONGODB_05, MONGODB_06, MONGODB_07, MONGODB_08, MONGODB_09, MONGODB_10, MONGODB_11, MONGODB_12, MONGODB_13, MONGODB_14, MONGODB_15, MONGODB_16, MONGODB_17, MONGODB_18, MONGODB_19, MONGODB_20, MONGODB_21, MONGODB_22, MONGODB_30, MONGODB_31, MONGODB_32, MONGODB_33, MONGODB_34, MONGODB_40, MONGODB_41, MONGODB_42, MONGODB_43};
   }
}
