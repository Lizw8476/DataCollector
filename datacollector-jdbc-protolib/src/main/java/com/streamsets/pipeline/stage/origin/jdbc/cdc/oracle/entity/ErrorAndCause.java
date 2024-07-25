package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity;

import com.streamsets.pipeline.lib.jdbc.JdbcErrors;

public class ErrorAndCause {
   private final JdbcErrors error;
   private final Throwable throwable;

   public ErrorAndCause(JdbcErrors error, Throwable throwable) {
      this.error = error;
      this.throwable = throwable;
   }

   public JdbcErrors getError() {
      return this.error;
   }

   public Throwable getThrowable() {
      return this.throwable;
   }
}
