package com.streamsets.pipeline.stage.common.s3;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   S3_COMMON_01("Cannot connect to Amazon S3", "Cannot connect to Amazon S3. Reason : {}", "Check that the provided AWS authentication details are correct, that the used role has the appropriate permissions and that the requested resources exist and are accessible from your network"),
   S3_COMMON_02("Access forbidden to the requested S3 resources", "Access forbidden to the requested S3 resources. Reason: {}", "Check that the provided AWS authentication details are correct and that the used role has the appropriate permissions to access the requested resources"),
   S3_COMMON_03("The provided AWS Access Key ID does not exist", "Cannot connect to Amazon S3. Reason: {}", "Check that the provided AWS Access Key ID is valid"),
   S3_COMMON_04("The provided AWS Credentials are not valid", "Cannot connect to Amazon S3. Reason: {}", "Check that the provided AWS credentials are valid and match the authentication method"),
   S3_COMMON_05("Access Forbidden to S3: The requested resources do not have public access", "Access Forbidden to S3: The requested resources do not have public access. Reason: {}", "It looks like you are trying to access S3 resources with anonymous authentication. Only public resources can be accessed this way. Check that the requested resources have public access, or either try another method of authentication to S3."),
   S3_COMMON_10("Cannot access the S3 bucket '{}'", "Cannot access the S3 bucket '{}'. Reason : {}", "Check that the provided credentials are correct, that they have the appropriate permissions to access the bucket and that the requested resources exist and are accessible from your network"),
   S3_COMMON_11("Bucket name cannot be empty", "Bucket name cannot be empty", "Verify that the bucket name field is not empty"),
   S3_COMMON_12("Bucket '{}' does not exist", "Bucket '{}' does not exist", "Make sure the bucket name is spelled correctly and check the bucket access policies as well as the user permissions"),
   S3_COMMON_13("S3 Resource not found: {}", "Resource not found: {}. Reason: {}", "Make sure the resource name is spelled correctly (both Common Prefix and Prefix Pattern) and check that it exists in the provided bucket. If the Prefix Pattern does not include a wildcard (*), it is understood to be a unique resource with its path defined as <bucket>/<commonPrefix><prefixPattern>.");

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
      return new Errors[]{S3_COMMON_01, S3_COMMON_02, S3_COMMON_03, S3_COMMON_04, S3_COMMON_05, S3_COMMON_10, S3_COMMON_11, S3_COMMON_12, S3_COMMON_13};
   }
}
