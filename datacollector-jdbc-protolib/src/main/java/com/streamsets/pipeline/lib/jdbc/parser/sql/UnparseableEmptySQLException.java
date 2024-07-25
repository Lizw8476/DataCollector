package com.streamsets.pipeline.lib.jdbc.parser.sql;

public class UnparseableEmptySQLException extends UnparseableSQLException {
   public UnparseableEmptySQLException(String sql) {
      super(sql);
   }

   public String getMessage() {
      return this.sql == null ? "Can't process a NULL SQL." : "Can't process an empty sql.";
   }
}
