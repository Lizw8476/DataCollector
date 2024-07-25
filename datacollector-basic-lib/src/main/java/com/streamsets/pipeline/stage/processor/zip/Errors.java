package com.streamsets.pipeline.stage.processor.zip;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   ZIP_00("Fields '{}' are not a LIST or LIST_MAP"),
   ZIP_01("Fields to zip do not exist: {}");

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
      return new Errors[]{ZIP_00, ZIP_01};
   }
}
