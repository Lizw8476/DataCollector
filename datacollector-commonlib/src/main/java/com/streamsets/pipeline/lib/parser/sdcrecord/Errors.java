package com.streamsets.pipeline.lib.parser.sdcrecord;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   SDC_RECORD_PARSER_00("Could advance reader '{}' to '{}' offset"),
   SDC_RECORD_PARSER_01("Error reading header from stream, reason {}"),
   SDC_RECORD_PARSER_02("Unsupported Data Format number '{}' encountered in the stream.");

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
      return new Errors[]{SDC_RECORD_PARSER_00, SDC_RECORD_PARSER_01, SDC_RECORD_PARSER_02};
   }
}
