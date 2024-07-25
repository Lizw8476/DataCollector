package com.streamsets.pipeline.stage.common.redshift;

import com.streamsets.pipeline.api.ErrorCode;

public enum Errors implements ErrorCode {
   REDSHIFT_00("Amazon Redshift JDBC driver is required for using AWS Credentials to login. Please download the Amazon Redshift driver and add as an external lib"),
   REDSHIFT_01("Could not connect to Redshift DB due to error: {}");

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
      return new Errors[]{REDSHIFT_00, REDSHIFT_01};
   }
}
