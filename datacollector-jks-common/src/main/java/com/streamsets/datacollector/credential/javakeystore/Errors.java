package com.streamsets.datacollector.credential.javakeystore;

import com.streamsets.pipeline.api.ErrorCode;

public enum Errors implements ErrorCode {
   JKS_CRED_STORE_000("Missing configuration '{}'"),
   JKS_CRED_STORE_001("File '{}' does not exist"),
   JKS_CRED_STORE_002("Invalid KeyStore type '{}'"),
   JKS_CRED_STORE_003("Credential '{}' not found"),
   JKS_CRED_STORE_004("Credential '{}' could not be retrieved: {}"),
   JKS_CRED_STORE_005("Error initializing Credential Store. Reason : {}");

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
      return new Errors[]{JKS_CRED_STORE_000, JKS_CRED_STORE_001, JKS_CRED_STORE_002, JKS_CRED_STORE_003, JKS_CRED_STORE_004, JKS_CRED_STORE_005};
   }
}
