package com.streamsets.pipeline.stage.processor.xmlflattener;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   XMLF_01("Invalid attribute delimiter value '{}'"),
   XMLF_02("Invalid field delimiter value '{}'");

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
      return new Errors[]{XMLF_01, XMLF_02};
   }
}
