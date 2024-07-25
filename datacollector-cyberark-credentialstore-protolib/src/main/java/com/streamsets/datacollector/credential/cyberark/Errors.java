package com.streamsets.datacollector.credential.cyberark;

import com.streamsets.pipeline.api.ErrorCode;

public enum Errors implements ErrorCode {
   CYBERARCK_000("Store '{}' could not initialize CyberArk credential fetcher: {}"),
   CYBERARCK_001("Store '{}' couldn't retrieve credential '{}': {}"),
   CYBERARCK_002("Store '{}' failed to retrieve credential '{}', will wait '{}' ms"),
   CYBERARCK_003("Store '{}' error while making webservice call to '{}': {}"),
   CYBERARCK_004("Store '{}' URL '{}'. HTTP status '{}' message '{}'. CyberArk error code '{}' message '{}'"),
   CYBERARCK_005("The secret name '{}' does not follow the format <safe><separator><folder><separator><object name>[<separator><element name>]");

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
      return new Errors[]{CYBERARCK_000, CYBERARCK_001, CYBERARCK_002, CYBERARCK_003, CYBERARCK_004, CYBERARCK_005};
   }
}
