package com.streamsets.pipeline.lib.jdbc.parser.sql;

public class UnparseableSQLException extends Exception {
   public final String sql;

   public UnparseableSQLException(String sql) {
      this.sql = sql;
   }

   public String getMessage() {
      return "Cannot process SQL: " + this.sql;
   }
}
