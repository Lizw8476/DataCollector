package com.streamsets.pipeline.stage.conf;

import com.streamsets.pipeline.api.ErrorCode;

public enum Errors implements ErrorCode {
   SYANPSE_00("Could not connect to Azure Synapse: {}");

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
      return new Errors[]{SYANPSE_00};
   }
}
