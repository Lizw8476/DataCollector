package com.streamsets.pipeline.lib.parser;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   DATA_PARSER_00("Cannot open file '{}'"),
   DATA_PARSER_01("Error creating parser : '{}'"),
   DATA_PARSER_02("Parser error: '{}'"),
   DATA_PARSER_03("Failed to parse/load schema from registry: {}"),
   DATA_PARSER_04("Error attempting to parse delimited record: {}"),
   DATA_PARSER_05("{} attempting to read bytes from ByteArrayInputStream: {}"),
   DATA_PARSER_06("Parser error. Cannot seek to position {}. {}");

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
      return new Errors[]{DATA_PARSER_00, DATA_PARSER_01, DATA_PARSER_02, DATA_PARSER_03, DATA_PARSER_04, DATA_PARSER_05, DATA_PARSER_06};
   }
}
