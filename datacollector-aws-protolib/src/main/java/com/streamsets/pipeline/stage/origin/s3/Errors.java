package com.streamsets.pipeline.stage.origin.s3;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   S3_SPOOLDIR_01("Failed to process object '{}' at position '{}'", "Failed to process object '{}' at position '{}': {}", ""),
   S3_SPOOLDIR_02("Object with key '{}' at offset '{}' exceeds maximum length", "Object with key '{}' at offset '{}' exceeds maximum length", ""),
   S3_SPOOLDIR_03("Object '{}' could not be fully processed, failed on '{}' offset", "Object '{}' could not be fully processed, failed on '{}' offset: {}", ""),
   S3_SPOOLDIR_04("Buffer Limit must be equal or greater than {}KB and equal or less than {}MB", "Buffer Limit must be equal or greater than {}KB and equal or less than {}MB", ""),
   S3_SPOOLDIR_06("Prefix Pattern cannot be empty", "Prefix Pattern cannot be empty", ""),
   S3_SPOOLDIR_07("Error Handling cannot be {} when Post Processing is {}", "Error Handling cannot be {} when Post Processing is {}", "Either set Post Processing to None or configure Error Handling to Archive or Delete"),
   S3_SPOOLDIR_10("Endpoint cannot be empty when 'Other' region is selected", "Endpoint cannot be empty when 'Other' region is selected", ""),
   S3_SPOOLDIR_13("Post Process Prefix cannot be empty when Post Processing is set to Archive", "Post Process Prefix cannot be empty when Post Processing is set to Archive", ""),
   S3_SPOOLDIR_14("Absolute source path cannot be the same as the absolute post processing path: '{}'", "Absolute source path cannot be the same as the absolute post processing path: '{}'", "Choose either a different Post Process Bucket or a different Post Process Prefix for the archived files in Post Processing"),
   S3_SPOOLDIR_15("Custom Region cannot be empty when 'Other' is selected as a Signing Region", "Custom Region cannot be empty when 'Other' is selected as a Signing Region", ""),
   S3_SPOOLDIR_21("Found invalid offset value '{}'", "Found invalid offset value '{}'", ""),
   S3_SPOOLDIR_23("Unable to fetch object, reason : {}", "Unable to fetch object, reason : {}", ""),
   S3_SPOOLDIR_24("Unable to move object, reason : {}", "Unable to move object, reason : {}", ""),
   S3_SPOOLDIR_25("Unable to get object content, reason : {}", "Unable to get object content, reason : {}", ""),
   S3_SPOOLDIR_26("S3 runner failed. Reason {}", "S3 runner failed. Reason {}", ""),
   S3_SPOOLDIR_27("Batch size greater than maximal batch size allowed in sdc.properties, maxBatchSize: {}", "Batch size greater than maximal batch size allowed in sdc.properties, maxBatchSize: {}", "");

   private final String humanReadableMessage;
   private final String technicalMessage;
   private final String remediationSteps;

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
      return this.technicalMessage.isEmpty() ? this.humanReadableMessage : this.technicalMessage;
   }

   public String getRemediationSteps() {
      return this.remediationSteps;
   }

   // $FF: synthetic method
   private static Errors[] $values() {
      return new Errors[]{S3_SPOOLDIR_01, S3_SPOOLDIR_02, S3_SPOOLDIR_03, S3_SPOOLDIR_04, S3_SPOOLDIR_06, S3_SPOOLDIR_07, S3_SPOOLDIR_10, S3_SPOOLDIR_13, S3_SPOOLDIR_14, S3_SPOOLDIR_15, S3_SPOOLDIR_21, S3_SPOOLDIR_23, S3_SPOOLDIR_24, S3_SPOOLDIR_25, S3_SPOOLDIR_26, S3_SPOOLDIR_27};
   }
}
