package com.streamsets.pipeline.lib.couchbase;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   COUCHBASE_00("Error connecting to Couchbase. Check pipeline logs for more information."),
   COUCHBASE_01("Error executing pipeline: {}"),
   COUCHBASE_02("{} '{}' does not exist or is not accessible"),
   COUCHBASE_03("Error authenticating Couchbase."),
   COUCHBASE_04("Bucket '{}'; Scope '{}'; Collection '{}'; does not exist or is not accessible: {}"),
   COUCHBASE_05("SDK Environment property name is invalid: {}"),
   COUCHBASE_06("SDK Environment property cannot be changed: {}"),
   COUCHBASE_07("Document key is required"),
   COUCHBASE_08("Unparsable CDC operation"),
   COUCHBASE_09("Unsupported CDC operation"),
   COUCHBASE_10("Unable to perform full document write"),
   COUCHBASE_11("Unable to perform sub-document write"),
   COUCHBASE_12("Unable to serialize sub-document fragment"),
   COUCHBASE_13("Unparsable sub-document operation"),
   COUCHBASE_14("Unsupported sub-document operation"),
   COUCHBASE_15("Unparsable CAS header value (couchbase.cas)"),
   COUCHBASE_16("Unparsable document key"),
   COUCHBASE_17("Unparsable TTL value"),
   COUCHBASE_18("Unparsable sub-document path"),
   COUCHBASE_19("Unable to serialize record."),
   COUCHBASE_20("Unable to perform sub-document lookup"),
   COUCHBASE_21("Unable to perform full document lookup"),
   COUCHBASE_22("Unparsable N1QL query"),
   COUCHBASE_23("Error executing N1QL query"),
   COUCHBASE_24("No results for N1QL query"),
   COUCHBASE_25("Sub-document path not found"),
   COUCHBASE_26("Document does not exist"),
   COUCHBASE_27("Configured property not returned for N1QL query"),
   COUCHBASE_28("Data Format is required"),
   COUCHBASE_29("Node list is required"),
   COUCHBASE_30("KV Timeout must be greater than 0"),
   COUCHBASE_31("Connect Timeout must be greater than 0"),
   COUCHBASE_32("Disconnect Timeout must be greater than 0"),
   COUCHBASE_33("Authentication Mode is required"),
   COUCHBASE_34("User Name is required in user authentication mode"),
   COUCHBASE_35("Password is required in user authentication mode"),
   COUCHBASE_36("Document Time-To-Live cannot be negative"),
   COUCHBASE_37("Sub-document lookup requires at least one operation"),
   COUCHBASE_38("Unable to verify if document with key {} exists in the database: {}"),
   COUCHBASE_39("Batch size configured at stage level ({}) is higher than the one configured in sdc.properties ({})"),
   COUCHBASE_40("Couchbase Runner failed. Reason {}"),
   COUCHBASE_41("Bucket configuration contains duplicate entries: {} and {}"),
   COUCHBASE_43("Unable to process Couchbase bucket {}: {}"),
   COUCHBASE_44("Unable to process Couchbase document '{}' in bucket {}: {}"),
   COUCHBASE_45("Bucket list cannot be empty"),
   COUCHBASE_46("{} configuration cannot be empty"),
   COUCHBASE_47("Error executing query {}: {}"),
   COUCHBASE_48("Document does not exist with the given id"),
   COUCHBASE_49("Document with the given id already exists"),
   COUCHBASE_50("Not enough replicas configured on the bucket"),
   COUCHBASE_51("The requested durability guarantees require more than one cluster."),
   COUCHBASE_52("Sub-path parameter has a syntax error or is not correct for the operation"),
   COUCHBASE_53("Unable to perform document"),
   COUCHBASE_100("Failed to read JSON-based offset");

   private final String humanReadableMessage;
   private final String technicalMessage;
   private final String remediationSteps;

   private Errors(String message) {
      this(message, message, "");
   }

   private Errors(String humanReadableMessage, String technicalMessage, String remediationSteps) {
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
      return this.technicalMessage;
   }

   public String getRemediationSteps() {
      return this.remediationSteps;
   }

   // $FF: synthetic method
   private static Errors[] $values() {
      return new Errors[]{COUCHBASE_00, COUCHBASE_01, COUCHBASE_02, COUCHBASE_03, COUCHBASE_04, COUCHBASE_05, COUCHBASE_06, COUCHBASE_07, COUCHBASE_08, COUCHBASE_09, COUCHBASE_10, COUCHBASE_11, COUCHBASE_12, COUCHBASE_13, COUCHBASE_14, COUCHBASE_15, COUCHBASE_16, COUCHBASE_17, COUCHBASE_18, COUCHBASE_19, COUCHBASE_20, COUCHBASE_21, COUCHBASE_22, COUCHBASE_23, COUCHBASE_24, COUCHBASE_25, COUCHBASE_26, COUCHBASE_27, COUCHBASE_28, COUCHBASE_29, COUCHBASE_30, COUCHBASE_31, COUCHBASE_32, COUCHBASE_33, COUCHBASE_34, COUCHBASE_35, COUCHBASE_36, COUCHBASE_37, COUCHBASE_38, COUCHBASE_39, COUCHBASE_40, COUCHBASE_41, COUCHBASE_43, COUCHBASE_44, COUCHBASE_45, COUCHBASE_46, COUCHBASE_47, COUCHBASE_48, COUCHBASE_49, COUCHBASE_50, COUCHBASE_51, COUCHBASE_52, COUCHBASE_53, COUCHBASE_100};
   }
}
