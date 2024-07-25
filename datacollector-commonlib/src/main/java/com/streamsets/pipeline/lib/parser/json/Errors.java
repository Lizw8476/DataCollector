package com.streamsets.pipeline.lib.parser.json;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   JSON_PARSER_00("Cannot advance reader '{}' to offset '{}'"),
   JSON_PARSER_01("Cannot parse JSON: readerId '{}', offset '{}', unsupported type '{}'"),
   JSON_PARSER_02("JSON object exceeded maximum length: readerId '{}', offset '{}', maximum length '{}'");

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
      return new Errors[]{JSON_PARSER_00, JSON_PARSER_01, JSON_PARSER_02};
   }
}
