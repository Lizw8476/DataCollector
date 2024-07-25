package com.streamsets.pipeline.stage.executor.emailexecutor;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   EMAIL_01("EL parse failed for subject"),
   EMAIL_02("EL parse failed for email body"),
   EMAIL_03("EL parse error on '{}'"),
   EMAIL_05("Record exception processing ELs"),
   EMAIL_06("EL parse failed for condition"),
   EMAIL_07("EL parse failed for email address");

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
      return new Errors[]{EMAIL_01, EMAIL_02, EMAIL_03, EMAIL_05, EMAIL_06, EMAIL_07};
   }
}
