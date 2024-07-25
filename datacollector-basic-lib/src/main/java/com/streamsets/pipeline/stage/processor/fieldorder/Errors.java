package com.streamsets.pipeline.stage.processor.fieldorder;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   FIELD_ORDER_001("Missing required fields: {}"),
   FIELD_ORDER_002("Extra fields: {}"),
   FIELD_ORDER_003("There are duplicate field(s) in fields and ignore fields: {}");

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
      return new Errors[]{FIELD_ORDER_001, FIELD_ORDER_002, FIELD_ORDER_003};
   }
}
