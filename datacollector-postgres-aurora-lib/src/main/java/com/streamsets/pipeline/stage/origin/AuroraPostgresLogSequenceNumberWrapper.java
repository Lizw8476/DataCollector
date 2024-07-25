package com.streamsets.pipeline.stage.origin;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.LogSequenceNumberWrapper;
import software.aws.rds.jdbc.postgresql.shading.org.postgresql.replication.LogSequenceNumber;

public class AuroraPostgresLogSequenceNumberWrapper extends LogSequenceNumberWrapper {
   public AuroraPostgresLogSequenceNumberWrapper(LogSequenceNumber logSequenceNumber) {
      super(logSequenceNumber);
   }

   public String getAsString() {
      return this.get() == null ? null : ((LogSequenceNumber)this.get()).asString();
   }
}
