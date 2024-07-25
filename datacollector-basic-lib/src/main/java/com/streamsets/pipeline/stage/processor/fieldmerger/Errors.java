package com.streamsets.pipeline.stage.processor.fieldmerger;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   FIELD_MERGER_00("Record '{}' does not contain fields '{}'"),
   FIELD_MERGER_01("Fields '{}' cannot be overwritten for record '{}'"),
   FIELD_MERGER_02("Cannot merge field of type {} with field of type {}"),
   FIELD_MERGER_03("Field merger only supports LIST and MAP types"),
   FIELD_MERGER_04("Parent field for target does not exist");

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
      return new Errors[]{FIELD_MERGER_00, FIELD_MERGER_01, FIELD_MERGER_02, FIELD_MERGER_03, FIELD_MERGER_04};
   }
}
