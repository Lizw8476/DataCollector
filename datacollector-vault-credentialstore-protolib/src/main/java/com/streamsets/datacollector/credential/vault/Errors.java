package com.streamsets.datacollector.credential.vault;

import com.streamsets.pipeline.api.ErrorCode;

public enum Errors implements ErrorCode {
   VAULT_000("Couldn't create Vault CredentialStore '{}': {}"),
   VAULT_001("Couldn't retrieve credential '{}': {}");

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
      return new Errors[]{VAULT_000, VAULT_001};
   }
}
