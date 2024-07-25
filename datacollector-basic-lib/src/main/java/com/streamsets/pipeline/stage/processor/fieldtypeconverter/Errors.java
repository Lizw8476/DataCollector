package com.streamsets.pipeline.stage.processor.fieldtypeconverter;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   CONVERTER_00("Failed to convert field '{}' of type '{}' with value '{}' to type '{}'"),
   CONVERTER_03("ZonedDateTime requires year, month, day of month, hour fields and either the Zone Offset or ZoneId"),
   CONVERTER_04("Invalid conversion: ZONED_DATETIME to '{}'. The only valid conversion for field type ZONED_DATETIME is to/from STRING type.");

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
      return new Errors[]{CONVERTER_00, CONVERTER_03, CONVERTER_04};
   }
}
