package com.streamsets.datacollector.restapi;

import com.streamsets.pipeline.api.ErrorCode;

public enum RestErrors implements ErrorCode {
   REST_1000("Stage library {} version {} requires SDC version at least {} (current version is {})"),
   REST_1001("Unable to find to find following stage libraries in repository list: {}"),
   REST_1002("Stage library {} already installed on version {}"),
   REST_1003("Failed to create directory: {}"),
   REST_1004("Environment variable 'STREAMSETS_LIBRARIES_EXTRA_DIR' is not set"),
   REST_1005("Invalid library name '{}'");

   private final String message;

   private RestErrors(String message) {
      this.message = message;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.message;
   }

   // $FF: synthetic method
   private static RestErrors[] $values() {
      return new RestErrors[]{REST_1000, REST_1001, REST_1002, REST_1003, REST_1004, REST_1005};
   }
}
