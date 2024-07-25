package com.streamsets.pipeline.stage.destination.s3;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   S3_01("Bucket name is empty for record {}", "Bucket name is empty for record {}", ""),
   S3_02("Bucket '{}' does not exist", "Bucket '{}' does not exist", ""),
   S3_03("Invalid partition template expression '{}': {}", "Invalid partition template expression '{}': {}", ""),
   S3_04("Invalid time basis expression '{}': {}", "Invalid time basis expression '{}': {}", ""),
   S3_05("File Name Prefix cannot be empty", "File Name Prefix cannot be empty", ""),
   S3_06("File Name Suffix contains '/' or starts with '.'", "File Name Suffix contains '/' or starts with '.'", ""),
   S3_07("AWS S3 bucket name should not contain '/', please make sure it is just the bucket name and not the path", "AWS S3 bucket name should not contain '/', please make sure it is just the bucket name and not the path", ""),
   S3_10("A problem occurred while generating JSON for the security context", "A problem occurred while generating JSON for the security context", ""),
   S3_20("Cannot connect to Amazon S3, reason : {}", "Cannot connect to Amazon S3, reason : {}", ""),
   S3_21("Unable to write object to Amazon S3, reason : {}", "Unable to write object to Amazon S3, reason : {}", ""),
   S3_30("Unsupported data format '{}'", "Unsupported data format '{}'", ""),
   S3_31("Field cannot be empty", "Field cannot be empty", ""),
   S3_32("Error serializing record '{}': {}", "Error serializing record '{}': {}", ""),
   S3_40("Internal Error {}", "Internal Error {}", ""),
   S3_50("Compression Option not supported for Whole file Data format", "Compression Option not supported for Whole file Data format", ""),
   S3_51("Object Key {} already exists", "Object Key {} already exists", ""),
   S3_52("Cannot Write Record : {}", "Cannot Write Record : {}", "");

   private final String humanReadableMessage;
   private final String technicalMessage;
   private final String remediationSteps;

   private Errors(String message) {
      this(message, message, "");
   }

   private Errors(String humanReadableMessage, String technicalMessage) {
      this(humanReadableMessage, technicalMessage, "");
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
      return this.technicalMessage.isEmpty() ? this.humanReadableMessage : this.technicalMessage;
   }

   public String getRemediationSteps() {
      return this.remediationSteps;
   }

   // $FF: synthetic method
   private static Errors[] $values() {
      return new Errors[]{S3_01, S3_02, S3_03, S3_04, S3_05, S3_06, S3_07, S3_10, S3_20, S3_21, S3_30, S3_31, S3_32, S3_40, S3_50, S3_51, S3_52};
   }
}
