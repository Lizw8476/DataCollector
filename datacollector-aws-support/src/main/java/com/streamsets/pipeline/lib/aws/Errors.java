package com.streamsets.pipeline.lib.aws;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   AWS_01("A problem occurred while generating JSON for the security context"),
   AWS_02("You can associate up to {} tags with an object. Found {}");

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
      return new Errors[]{AWS_01, AWS_02};
   }
}
