package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common;

public abstract class LogSequenceNumberWrapper {
   Object logSequenceNumber;

   public LogSequenceNumberWrapper(Object logSequenceNumber) {
      this.logSequenceNumber = logSequenceNumber;
   }

   public Object get() {
      return this.logSequenceNumber;
   }

   public abstract String getAsString();
}
