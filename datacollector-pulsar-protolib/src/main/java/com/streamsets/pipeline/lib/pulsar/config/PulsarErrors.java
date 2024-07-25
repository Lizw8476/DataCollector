package com.streamsets.pipeline.lib.pulsar.config;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum PulsarErrors implements ErrorCode {
   PULSAR_00("Could not create Pulsar client with service URL '{}': {}"),
   PULSAR_01("Could not write record: {}"),
   PULSAR_02("Cloud not evaluate record expression: {}"),
   PULSAR_03("Error when sending message to destination '{}': {}"),
   PULSAR_04("Cloud not send message to destination '{}': {}"),
   PULSAR_05("Could not create Pulsar consumer for topic pattern '{}' and subscription '{}': {}"),
   PULSAR_06("Could not create Pulsar consumer with topics list for subscription '{}': {}"),
   PULSAR_07("Error when acknowledging message with message ID '{}' : {}"),
   PULSAR_08("Error when consuming messages: {}"),
   PULSAR_09("Cannot parse record from message '{}': {}"),
   PULSAR_10("Could not create Pulsar consumer with destination topic '{}' and subscription '{}': {}"),
   PULSAR_11("Certification Authority certificate file path cannot be null nor empty"),
   PULSAR_12("Certification Authority certificate file not found at specified location. Relative path is '{}' and full path is '{}'"),
   PULSAR_13("Client certificate file path cannot be null nor empty"),
   PULSAR_14("Client certificate file not found at specified location. Relative path is '{}' and full path is '{}'"),
   PULSAR_15("Client key file path cannot be null nor empty"),
   PULSAR_16("Client key file not found at specified location. Relative path is '{}' and full path is '{}'"),
   PULSAR_17("Error setting up TLS Authentication, check the content of the provided configuration files: {}"),
   PULSAR_18("Batch size greater than maximal batch size allowed in sdc.properties, maxBatchSize: {}"),
   PULSAR_19("Malformed issuer URL or credentials file {}. Ensure both are correct and accessible."),
   PULSAR_20("Schema option not supported: {}"),
   PULSAR_21("The provided schema is not compatible with the topic '{}' schema."),
   PULSAR_22("Error parsing SchemaInfo. Exception message: {}"),
   PULSAR_23("Schema type '{}' not supported"),
   PULSAR_24("The data format is not compatible with the schema: {}"),
   PULSAR_25("Schema configuration not valid: {}"),
   PULSAR_26("JSON Web Token can not be empty"),
   PULSAR_27("Oauth Issuer URL is not a valid URL: {}"),
   PULSAR_28("Oauth Credentials URL is not a valid URL: {}"),
   PULSAR_29("Only one Authentication method can be used at a time"),
   PULSAR_30("Batch size greater than maximal batch size allowed in sdc.properties, maxBatchSize: {}"),
   PULSAR_31("Error scheduling the tasks for the execution: {}"),
   PULSAR_32("The task was cancelled unexpectedly: {}"),
   PULSAR_33("An error occurs while executing a task: {}");

   private final String msg;

   private PulsarErrors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static PulsarErrors[] $values() {
      return new PulsarErrors[]{PULSAR_00, PULSAR_01, PULSAR_02, PULSAR_03, PULSAR_04, PULSAR_05, PULSAR_06, PULSAR_07, PULSAR_08, PULSAR_09, PULSAR_10, PULSAR_11, PULSAR_12, PULSAR_13, PULSAR_14, PULSAR_15, PULSAR_16, PULSAR_17, PULSAR_18, PULSAR_19, PULSAR_20, PULSAR_21, PULSAR_22, PULSAR_23, PULSAR_24, PULSAR_25, PULSAR_26, PULSAR_27, PULSAR_28, PULSAR_29, PULSAR_30, PULSAR_31, PULSAR_32, PULSAR_33};
   }
}
