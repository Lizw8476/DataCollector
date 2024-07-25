package com.streamsets.pipeline.stage.origin.lib;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum ParserErrors implements ErrorCode {
   PARSER_01("Unsupported charset '{}'"),
   PARSER_02("Invalid XML element name or XPath expression '{}': {}"),
   PARSER_03("Cannot parse record from message '{}': {}"),
   PARSER_04("Max data object length cannot be less than 1"),
   PARSER_05("Unsupported data format '{}'"),
   PARSER_06("Messages with XML data cannot have multiple XML documents in a single message"),
   PARSER_07("Avro Schema must be specified"),
   PARSER_08("After error '{}' parsing message, another error '{}' was encountered while trying to serialize message '{}' of container '{}'"),
   PARSER_09("Unmapped XPath namespace prefixes defined in record separator {}");

   private final String msg;

   private ParserErrors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static ParserErrors[] $values() {
      return new ParserErrors[]{PARSER_01, PARSER_02, PARSER_03, PARSER_04, PARSER_05, PARSER_06, PARSER_07, PARSER_08, PARSER_09};
   }
}
