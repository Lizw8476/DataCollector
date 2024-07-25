package com.streamsets.pipeline.lib.parser.wholefile;

import com.streamsets.pipeline.api.ErrorCode;

public enum Errors implements ErrorCode {
   WHOLE_FILE_PARSER_ERROR_0("Record is missing the mandatory Metadata information : {}.");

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
      return new Errors[]{WHOLE_FILE_PARSER_ERROR_0};
   }
}
