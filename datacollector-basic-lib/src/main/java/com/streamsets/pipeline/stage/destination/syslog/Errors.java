package com.streamsets.pipeline.stage.destination.syslog;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   SYSLOG_00("A configuration is invalid because: {}"),
   SYSLOG_01("Unable to send to syslog: {}");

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
      return new Errors[]{SYSLOG_00, SYSLOG_01};
   }
}
