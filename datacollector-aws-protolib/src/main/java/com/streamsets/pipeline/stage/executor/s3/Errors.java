package com.streamsets.pipeline.stage.executor.s3;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   S3_EXECUTOR_0000("Error: {}", "Error: {}", ""),
   S3_EXECUTOR_0001("Invalid EL Expression", "Invalid EL Expression", ""),
   S3_EXECUTOR_0002("Can't evaluate EL: {}", "Can't evaluate EL: {}", ""),
   S3_EXECUTOR_0003("Bucket can't be empty", "Bucket can't be empty", ""),
   S3_EXECUTOR_0004("Object key can't be empty", "Object key can't be empty", ""),
   S3_EXECUTOR_0005("AWS S3 bucket name should not contain '/', please make sure it is just the bucket name and not the path", "AWS S3 bucket name should not contain '/', please make sure it is just the bucket name and not the path", "");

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
      return new Errors[]{S3_EXECUTOR_0000, S3_EXECUTOR_0001, S3_EXECUTOR_0002, S3_EXECUTOR_0003, S3_EXECUTOR_0004, S3_EXECUTOR_0005};
   }
}
