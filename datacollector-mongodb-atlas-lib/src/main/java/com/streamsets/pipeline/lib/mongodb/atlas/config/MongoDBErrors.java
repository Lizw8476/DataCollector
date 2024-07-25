package com.streamsets.pipeline.lib.mongodb.atlas.config;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum MongoDBErrors implements ErrorCode {
   MONGODB_00("Failed to parse connection string: {}"),
   MONGODB_01("Failed to create MongoClient: {}"),
   MONGODB_02("Failed to get database: '{}'. {}"),
   MONGODB_03("Failed to get collection: '{}'. {}"),
   MONGODB_04("Failed to connect to server.  It's possible TLS/SSL needs to be enabled. {} {}"),
   MONGODB_05("Failure setting up TLS/SSL connection. {}"),
   MONGODB_06("Error retrieving documents from collection: '{}'"),
   MONGODB_07("Socket exception.  Your port might be invalid in the host address: '{}' or the MongoDB instance is not active. {}"),
   MONGODB_08("Failed to parse port: '{}'"),
   MONGODB_09("Unknown host: '{}'. Please verify your connection string. {} {}"),
   MONGODB_10("Failed to parse entry: {}"),
   MONGODB_11("Offset tracking field: '{}' missing from document: '{}'"),
   MONGODB_12("Error writing to database: {}"),
   MONGODB_13("Error serializing record: {}"),
   MONGODB_14("Unsupported operation type '{}' found in record {}"),
   MONGODB_15("Record operation type (i.e. insert, update) is not specified in the header for record {}"),
   MONGODB_16("Record {} does not contain the expected unique key field {}"),
   MONGODB_17("Error writing records to MongoDB: {}"),
   MONGODB_18("Operation '{}' requires unique key to be configured"),
   MONGODB_19("TLS path or file '{}' does not exist"),
   MONGODB_20("Failed to create offset of type {} using value [{}]"),
   MONGODB_21("Error parsing {} to Date"),
   MONGODB_22("Mongo Query Error: {} {}"),
   MONGODB_23("Failed to connect to Atlas cluster. Verify the Data Collector IP address {} is whitelisted and that your Atlas connection string is correct.  If on a slow connection, increase the Server Selection Timeout value in the Advanced tab. {}"),
   MONGODB_24("Credentials not provided in Credentials tab or built into the connection string."),
   MONGODB_25("Configuration value required"),
   MONGODB_30("Change document is missing the follow mandatory fields '{}'"),
   MONGODB_31("Oplog offset is invalid, Cannot parse offset '{}', offset should be of the form 'time_t::ordinal'. Reason {}"),
   MONGODB_32("Invalid Initial Offset value for '{}'. It should be greater than -1 if '{}' is not -1"),
   MONGODB_33("Invalid Oplog Collection Name '{}', Oplog collection should start with 'oplog.'"),
   MONGODB_34("Cannot create credential object: {}"),
   MONGODB_35("Mongo Authentication Failed {} {}"),
   MONGODB_36("Error parsing custom BSON filter: {}"),
   MONGODB_37("Database \"{}\" does not exist"),
   MONGODB_38("Collection \"{}\" does not exist in database \"{}\""),
   MONGODB_39("MongoDB version {}. Read from Change Stream requires MongoDB 4.0 or higher."),
   MONGODB_40("No results for query: '{}'"),
   MONGODB_41("Missing filters: record to document field mappings need to be provided."),
   MONGODB_42("Record does not contain values to perform lookup"),
   MONGODB_43("Batch size greater than maximal batch size allowed in sdc.properties, maxBatchSize: {}"),
   MONGODB_44("Unable to convert value {} to BSON Type {}"),
   MONGODB_45("Operation Types list can't be empty. Add at least one of the following operations allowed [\"INSERT\", \"UPDATE\", \"DELETE\"]"),
   MONGODB_46("Operation {} not allowed in MongoDB"),
   MONGODB_50("Invalid expression '{}': {}"),
   MONGODB_51("Invalid constant '{}': {}"),
   MONGODB_52("Cannot evaluate expression '{}' for record '{}': {}"),
   MONGODB_53("General MongoDB Error: {}"),
   MONGODB_54("MongoDB did not produce any change records.  Check your initial offset, operation types, and/or namespace filters"),
   MONGODB_55("{} failed after maximum number of retries due to connection issues: {}"),
   MONGODB_56("An error occurred while processing '{}'. Reason: {}");

   private final String humanReadableMessage;
   private final String technicalMessage;
   private final String remediationSteps;

   private MongoDBErrors(String humanReadableMessage) {
      this(humanReadableMessage, "", "");
   }

   private MongoDBErrors(String humanReadableMessage, String technicalMessage, String remediationSteps) {
      this.humanReadableMessage = humanReadableMessage;
      this.technicalMessage = technicalMessage;
      this.remediationSteps = remediationSteps;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.humanReadableMessage;
   }

   public String getTechnicalMessage() {
      return this.technicalMessage.isEmpty() ? this.humanReadableMessage : this.technicalMessage;
   }

   public String getRemediationSteps() {
      return this.remediationSteps;
   }

   // $FF: synthetic method
   private static MongoDBErrors[] $values() {
      return new MongoDBErrors[]{MONGODB_00, MONGODB_01, MONGODB_02, MONGODB_03, MONGODB_04, MONGODB_05, MONGODB_06, MONGODB_07, MONGODB_08, MONGODB_09, MONGODB_10, MONGODB_11, MONGODB_12, MONGODB_13, MONGODB_14, MONGODB_15, MONGODB_16, MONGODB_17, MONGODB_18, MONGODB_19, MONGODB_20, MONGODB_21, MONGODB_22, MONGODB_23, MONGODB_24, MONGODB_25, MONGODB_30, MONGODB_31, MONGODB_32, MONGODB_33, MONGODB_34, MONGODB_35, MONGODB_36, MONGODB_37, MONGODB_38, MONGODB_39, MONGODB_40, MONGODB_41, MONGODB_42, MONGODB_43, MONGODB_44, MONGODB_45, MONGODB_46, MONGODB_50, MONGODB_51, MONGODB_52, MONGODB_53, MONGODB_54, MONGODB_55, MONGODB_56};
   }
}
