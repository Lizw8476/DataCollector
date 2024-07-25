package com.streamsets.pipeline.lib.parser.delimited;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   DELIMITED_PARSER_00("Cannot advance reader '{}' to offset '{}'"),
   DELIMITED_PARSER_01("Unexpected number of columns at offset {}, contains {} fields whereas only {} are available in header"),
   DELIMITED_PARSER_02("There are multiple columns named \"{}\". With the Header Line property set to With Header Line, only one is kept. To avoid dropping any columns, change the header configuration."),
   DELIMITED_PARSER_03("There are multiple columns named \"{}\". Please consider changing the header configuration or changing the names of the columns.");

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
      return new Errors[]{DELIMITED_PARSER_00, DELIMITED_PARSER_01, DELIMITED_PARSER_02, DELIMITED_PARSER_03};
   }
}
