package com.streamsets.pipeline.stage.processor.parser;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   DATAPARSER_01("Cannot parse the field '{}' for record '{}': {}"),
   DATAPARSER_02("Cannot parse the field '{}' as type {} is not supported"),
   DATAPARSER_03("{} parsing the field '{}' as type {} for record '{}': {}"),
   DATAPARSER_04("IOException attempting to parse whole file field '{}' for record '{}': {}"),
   DATAPARSER_05("Input field '{}' does not exist in record '{}'");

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
      return new Errors[]{DATAPARSER_01, DATAPARSER_02, DATAPARSER_03, DATAPARSER_04, DATAPARSER_05};
   }
}
