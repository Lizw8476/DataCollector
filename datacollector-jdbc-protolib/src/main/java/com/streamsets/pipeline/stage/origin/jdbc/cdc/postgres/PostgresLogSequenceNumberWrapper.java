package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.LogSequenceNumberWrapper;
import org.postgresql.replication.LogSequenceNumber;

public class PostgresLogSequenceNumberWrapper extends LogSequenceNumberWrapper {
   public PostgresLogSequenceNumberWrapper(LogSequenceNumber logSequenceNumber) {
      super(logSequenceNumber);
   }

   public String getAsString() {
      return this.get() == null ? null : ((LogSequenceNumber)this.get()).asString();
   }
}
