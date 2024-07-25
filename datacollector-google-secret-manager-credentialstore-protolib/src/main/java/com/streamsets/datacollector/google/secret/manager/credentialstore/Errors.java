package com.streamsets.datacollector.google.secret.manager.credentialstore;

import com.streamsets.pipeline.api.ErrorCode;

public enum Errors implements ErrorCode {
   GOOGLE_SECRET_MANAGER_00("Configured delimiter cannot be null or empty"),
   GOOGLE_SECRET_MANAGER_01("Credential '{}' could not be retrieved"),
   GOOGLE_SECRET_MANAGER_02("Project Id cannot be empty"),
   GOOGLE_SECRET_MANAGER_03("The delimiter configured '{}' is present in the secret id or secret version: '{}'"),
   GOOGLE_SECRET_MANAGER_04("Invalid credentialsMode: '{}'"),
   GOOGLE_SECRET_MANAGER_05("The property credentialsJson cannot be empty for credentialsMode json"),
   GOOGLE_SECRET_MANAGER_06("There was an error reading the property credentialsJson: '{}'"),
   GOOGLE_SECRET_MANAGER_07("The property credentialsJsonPath cannot be empty for credentialsMode jsonPath"),
   GOOGLE_SECRET_MANAGER_08("The file in property credentialsJsonPath doesn't exist: '{}'"),
   GOOGLE_SECRET_MANAGER_09("There was an error reading the file from property credentialsJsonPath: '{}'");

   private final String message;

   private Errors(String message) {
      this.message = message;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.message;
   }

   // $FF: synthetic method
   private static Errors[] $values() {
      return new Errors[]{GOOGLE_SECRET_MANAGER_00, GOOGLE_SECRET_MANAGER_01, GOOGLE_SECRET_MANAGER_02, GOOGLE_SECRET_MANAGER_03, GOOGLE_SECRET_MANAGER_04, GOOGLE_SECRET_MANAGER_05, GOOGLE_SECRET_MANAGER_06, GOOGLE_SECRET_MANAGER_07, GOOGLE_SECRET_MANAGER_08, GOOGLE_SECRET_MANAGER_09};
   }
}
