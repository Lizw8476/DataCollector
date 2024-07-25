package com.streamsets.pipeline.stage.config;

import com.streamsets.pipeline.api.ErrorCode;

public enum Errors implements ErrorCode {
   CONNX_00("The ConnX JDBC URL must follow the format pattern 'jdbc:connx:DD=<DSN>;Gateway=<GATEWAY>;Port=<PORT>...'"),
   CONNX_01("Specified transform or group name does not exist: {}"),
   CONNX_02("Error validating transform: {}"),
   CONNX_03("Specifying a group requires CONNX DataSync 14.7 build 23301 or higher: {}"),
   CONNX_04("Failed to process batch");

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
      return new Errors[]{CONNX_00, CONNX_01, CONNX_02, CONNX_03, CONNX_04};
   }
}
