package com.streamsets.pipeline.stage.processor.fieldmask;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   MASK_00("Field(s) {} are not String in record '{}'"),
   MASK_01("{} is not a valid group number. The regular expression {} supports group numbers in range [1 - {}]"),
   MASK_02("Group numbers to show must be specified"),
   MASK_03("Regular Expression {} has no groups");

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
      return new Errors[]{MASK_00, MASK_01, MASK_02, MASK_03};
   }
}
