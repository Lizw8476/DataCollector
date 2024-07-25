package com.streamsets.datacollector.credential;

import com.streamsets.pipeline.api.ErrorCode;

public enum Errors implements ErrorCode {
   CREDENTIAL_STORE_000("Could not initialize: {}"),
   CREDENTIAL_STORE_001("Store ID '{}', user does not belong to group '{}', cannot access credential '{}'"),
   CREDENTIAL_STORE_002("Group {} does not have access rights to credential {} from store {}"),
   CREDENTIAL_STORE_003("Unable to obtain group access entry for credential {} in store {}");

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
      return new Errors[]{CREDENTIAL_STORE_000, CREDENTIAL_STORE_001, CREDENTIAL_STORE_002, CREDENTIAL_STORE_003};
   }
}
