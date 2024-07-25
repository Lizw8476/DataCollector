package com.streamsets.pipeline.lib.jdbc.parser.sql;

public class SQLParseException extends RuntimeException {
   public final String origin;
   public final String reason;

   public SQLParseException(String origin, String reason) {
      this.origin = origin;
      this.reason = reason;
   }

   public String getMessage() {
      return "Parse error: " + this.origin + " - " + this.reason;
   }
}
