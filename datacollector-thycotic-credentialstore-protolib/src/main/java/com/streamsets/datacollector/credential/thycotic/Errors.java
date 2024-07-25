package com.streamsets.datacollector.credential.thycotic;

import com.streamsets.pipeline.api.ErrorCode;

public enum Errors implements ErrorCode {
   THYCOTIC_00("Missing configuration '{}'"),
   THYCOTIC_01("Credential '{}' could not be retrieved"),
   THYCOTIC_02("Couldn't connect to the Thycotic Secret Server '{}'. Ensure url has correct format, username and password are correct, and web services are enabled");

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
      return new Errors[]{THYCOTIC_00, THYCOTIC_01, THYCOTIC_02};
   }
}
