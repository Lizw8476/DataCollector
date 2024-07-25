package com.streamsets.datacollector.credential.azure.keyvault;

import com.streamsets.pipeline.api.ErrorCode;

public enum Errors implements ErrorCode {
   KEY_VAULT_CRED_STORE_00("Missing configuration '{}'"),
   KEY_VAULT_CRED_STORE_01("Store '{}' failed to retrieve credential '{}', will wait '{}' ms"),
   KEY_VAULT_CRED_STORE_02("Credential '{}' could not be retrieved"),
   KEY_VAULT_CRED_STORE_03("Client cannot be created due exception: '{}'"),
   KEY_VAULT_CRED_STORE_04("Client authorization exception, wrong client id/key: '{}'"),
   KEY_VAULT_CRED_STORE_05("Azure Key Vault not available or not reachable. Please check configurations or Network."),
   KEY_VAULT_CRED_STORE_06("Credential '{}' could not be retrieved or does not exist. Credential Store: '{}'."),
   KEY_VAULT_CRED_STORE_07("Credential '{}' could not be retrieved or does not exist. Credential Store: '{}'."),
   KEY_VAULT_CRED_STORE_08("Credential '{}' could not be retrieved or does not exist. Credential Store: '{}'."),
   KEY_VAULT_CRED_STORE_09("Exception occurred when trying to connect to Azure Key Vault: '{}' Credential: '{}' Message: '{}'"),
   KEY_VAULT_CRED_STORE_10("The credential '{}' is not in the correct format. Must be a 1-127 character string, starting with a letter and containing only '0-9', 'a-z', 'A-Z', and '-'."),
   KEY_VAULT_CRED_STORE_11("If clientKeys authentication is set, client id and client key must be provided. Missing configuration: '{}'"),
   KEY_VAULT_CRED_STORE_12("Authentication method must be either clientKeys or managedIdentity. Authentication method: '{}'");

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
      return new Errors[]{KEY_VAULT_CRED_STORE_00, KEY_VAULT_CRED_STORE_01, KEY_VAULT_CRED_STORE_02, KEY_VAULT_CRED_STORE_03, KEY_VAULT_CRED_STORE_04, KEY_VAULT_CRED_STORE_05, KEY_VAULT_CRED_STORE_06, KEY_VAULT_CRED_STORE_07, KEY_VAULT_CRED_STORE_08, KEY_VAULT_CRED_STORE_09, KEY_VAULT_CRED_STORE_10, KEY_VAULT_CRED_STORE_11, KEY_VAULT_CRED_STORE_12};
   }
}
