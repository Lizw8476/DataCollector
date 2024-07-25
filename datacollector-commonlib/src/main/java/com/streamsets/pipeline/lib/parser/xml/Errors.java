package com.streamsets.pipeline.lib.parser.xml;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   XML_PARSER_00("Cannot advance reader '{}' to offset '{}'"),
   XML_PARSER_01("Cannot obtain current reader position: {}"),
   XML_PARSER_02("XML object exceeded maximum length: readerId '{}', offset '{}', maximum length '{}'"),
   XML_PARSER_03("Can't parse XML: {}");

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
      return new Errors[]{XML_PARSER_00, XML_PARSER_01, XML_PARSER_02, XML_PARSER_03};
   }
}
