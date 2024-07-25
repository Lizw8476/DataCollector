package com.streamsets.pipeline.stage.processor.fieldflattener;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   FIELD_FLATTENER_01("Field with path '{}' was not found in the record"),
   FIELD_FLATTENER_02("Flatten target field '{}' does not exists"),
   FIELD_FLATTENER_03("Flatten target field '{}' is not a MAP or LIST_MAP, it's {}"),
   FIELD_FLATTENER_04("Record already contains field '{}'");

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
      return new Errors[]{FIELD_FLATTENER_01, FIELD_FLATTENER_02, FIELD_FLATTENER_03, FIELD_FLATTENER_04};
   }
}
