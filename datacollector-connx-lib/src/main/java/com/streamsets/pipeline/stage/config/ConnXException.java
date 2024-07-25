package com.streamsets.pipeline.stage.config;

import java.sql.SQLException;

public class ConnXException extends Exception {
   private final String query;
   private final SQLException sqlException;

   public ConnXException(String query, SQLException sqlException) {
      super(query, sqlException);
      this.query = query;
      this.sqlException = sqlException;
   }

   public String getQuery() {
      return this.query;
   }

   public SQLException getSqlException() {
      return this.sqlException;
   }
}
