package com.streamsets.pipeline.lib.properties;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum EnumError implements ErrorCode {
   ENUM_000("Properties file <{}> unavailable"),
   ENUM_001("Unexpected exception while loading properties file <{}>"),
   ENUM_002("Enum item <{}> does not exist in properties file <{}>");

   private final String message;

   private EnumError(String message) {
      this.message = message;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.message;
   }

   // $FF: synthetic method
   private static EnumError[] $values() {
      return new EnumError[]{ENUM_000, ENUM_001, ENUM_002};
   }
}
