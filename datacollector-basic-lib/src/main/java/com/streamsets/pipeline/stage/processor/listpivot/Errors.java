package com.streamsets.pipeline.stage.processor.listpivot;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   LIST_PIVOT_00("Field '{}' is not a LIST, LIST_MAP, or MAP"),
   LIST_PIVOT_01("Record '{}' does not contain field '{}'"),
   LIST_PIVOT_02("Cannot save original field name without copying all fields."),
   LIST_PIVOT_03("Pivoted Items Path and Original Field Name Path can't contain the same value");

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
      return new Errors[]{LIST_PIVOT_00, LIST_PIVOT_01, LIST_PIVOT_02, LIST_PIVOT_03};
   }
}
