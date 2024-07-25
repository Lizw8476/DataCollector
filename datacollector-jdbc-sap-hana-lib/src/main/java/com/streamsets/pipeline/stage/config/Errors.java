package com.streamsets.pipeline.stage.config;

import com.streamsets.pipeline.api.ErrorCode;

public enum Errors implements ErrorCode {
   SAP_00("Could not get the connection from the data source and could not get the client info. Reason: {}");

   private final String msg;

   private Errors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static Errors[] $values() {
      return new Errors[]{SAP_00};
   }
}
