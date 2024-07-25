package com.streamsets.pipeline.lib.googlecloud;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   GOOGLE_01("Credentials file '{}' not found"),
   GOOGLE_02("Error reading credentials file");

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
      return new Errors[]{GOOGLE_01, GOOGLE_02};
   }
}
