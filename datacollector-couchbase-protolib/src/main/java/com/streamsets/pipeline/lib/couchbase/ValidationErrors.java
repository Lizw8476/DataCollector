package com.streamsets.pipeline.lib.couchbase;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum ValidationErrors implements ErrorCode {
   COUCHBASE_VALIDATION_00("{} '{}' does not exist or is not accessible"),
   COUCHBASE_VALIDATION_01("Error authenticating to Couchbase.", "Make sure that all the couchbase properties are properly set with the correct value", "Check the [Couchbase](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Destinations/Couchbase.html?hl=couchbase) documentation for more details"),
   COUCHBASE_VALIDATION_02("The Bucket '{}', with Scope '{}' and Collection '{}' does not exist or is not accessible", "The Bucket '{}', with Scope '{}' and Collection '{}' does not exist or is not accessible: {}"),
   COUCHBASE_VALIDATION_03("SDK Environment property name is invalid", "SDK Environment property name is invalid: {}"),
   COUCHBASE_VALIDATION_04("SDK Environment property cannot be changed", "SDK Environment property cannot be changed: {}"),
   COUCHBASE_VALIDATION_05("Document key cannot be empty. It's a required parameter"),
   COUCHBASE_VALIDATION_06("Data Format is required", "Data Format is required", "Please set a Data Format, the Couchbase destination writes data to Couchbase Server based on the data format that you select: AVRO, Binary, Delimited, JSON, SDC Record and Text"),
   COUCHBASE_VALIDATION_07("Node list is required", "Node list is required, at least one node is needed to connect to the Couchbase Server"),
   COUCHBASE_VALIDATION_08("Key-Value Timeout (ms) must be greater than 0", "Key-Value Timeout (ms) must be greater than 0", "The maximum number of milliseconds allowed to execute each key-value operation cannot be 0, please configure a valid value for this parameter."),
   COUCHBASE_VALIDATION_09("Connect Timeout must be greater than 0", "Connect Timeout must be greater than 0", "The maximum number of milliseconds allowed to connect to Couchbase Server cannot be 0, please configure a valid value for this parameter."),
   COUCHBASE_VALIDATION_10("Disconnect Timeout must be greater than 0", "Maximum number of milliseconds allowed to gracefully close a connection and cannot be 0"),
   COUCHBASE_VALIDATION_11("User Name is required to have access to Couchbase server"),
   COUCHBASE_VALIDATION_12("Password is required to have access to Couchbase server"),
   COUCHBASE_VALIDATION_13("{} configuration cannot be empty"),
   COUCHBASE_VALIDATION_14("Cannot use Advanced Environment Settings with the Couchbase 3.x stage library", "On stage library Couchbase 3.x, Couchbase changed their internal core, so it isn't possible to add advanced environment properties in this version", "Make sure that you are not using the Couchbase 3.x if you want to add some advanced environment settings, the usage of Advanced Environment variables is not supported by Couchbase 3.x. Take a look at the [Couchbase Destination](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Destinations/Couchbase.html?hl=couchbase) documentation for more information on the stage and our [Java Security Configuration](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Configuration/DCEnvironmentConfig.html#concept_rng_qym_q) for information on the advanced properties. Please, follow Couchbase's recommendations of [Client Settings](https://docs.couchbase.com/java-sdk/current/ref/client-settings.html) for this version."),
   COUCHBASE_VALIDATION_15("Authentication Mode is required", "Choose an authentication node is mandatory to connect to the Couchbase Server"),
   COUCHBASE_VALIDATION_17("{} contains an incorrect value for Couchbase {}.x", "{} contains an incorrect value for Couchbase {}.x", "Make sure that the value corresponds to a correct value to use on specific SDK. Take a look at the [Couchbase Destination](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Destinations/Couchbase.html?hl=couchbase) documentation for more information on which values can be used for SDK2 or SDK3."),
   COUCHBASE_VALIDATION_18("Cannot use {} on Couchbase {}.x"),
   COUCHBASE_VALIDATION_19("{} contains an incorrect value for Couchbase 2.x", "{} contains an incorrect value for Couchbase 2.x", "Make sure that the value is empty or using the '_default' value. Take a look at the [Couchbase Destination](https://docs.streamsets.com/portal/platform-datacollector/latest/datacollector/UserGuide/Destinations/Couchbase.html?hl=couchbase) documentation for more information on which values can be used for SDK2 or SDK3.");

   private final String humanReadableMessage;
   private final String technicalMessage;
   private final String remediationSteps;

   private ValidationErrors(String message) {
      this(message, message, "");
   }

   private ValidationErrors(String humanReadableMessage, String technicalMessage) {
      this(humanReadableMessage, technicalMessage, "");
   }

   private ValidationErrors(String humanReadableMessage, String technicalMessage, String remediationSteps) {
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
   private static ValidationErrors[] $values() {
      return new ValidationErrors[]{COUCHBASE_VALIDATION_00, COUCHBASE_VALIDATION_01, COUCHBASE_VALIDATION_02, COUCHBASE_VALIDATION_03, COUCHBASE_VALIDATION_04, COUCHBASE_VALIDATION_05, COUCHBASE_VALIDATION_06, COUCHBASE_VALIDATION_07, COUCHBASE_VALIDATION_08, COUCHBASE_VALIDATION_09, COUCHBASE_VALIDATION_10, COUCHBASE_VALIDATION_11, COUCHBASE_VALIDATION_12, COUCHBASE_VALIDATION_13, COUCHBASE_VALIDATION_14, COUCHBASE_VALIDATION_15, COUCHBASE_VALIDATION_17, COUCHBASE_VALIDATION_18, COUCHBASE_VALIDATION_19};
   }
}
