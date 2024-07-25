package com.streamsets.pipeline.stage.processor.groovy;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum GroovyErrors implements ErrorCode {
   GROOVY_00("Security Manager is not properly configured for Groovy: {}");

   private final String msg;

   private GroovyErrors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static GroovyErrors[] $values() {
      return new GroovyErrors[]{GROOVY_00};
   }
}
