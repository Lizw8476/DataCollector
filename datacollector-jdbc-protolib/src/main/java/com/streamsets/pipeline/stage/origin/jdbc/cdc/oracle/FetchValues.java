package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle;

import com.streamsets.pipeline.api.Label;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.companion.LogMinerDiskQueue;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.companion.LogMinerMemoryOverflowDiskQueue;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.companion.LogMinerMemoryQueue;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.companion.LogMinerQueue;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.companion.LogMinerResultSetQueue;
import java.io.IOException;

public enum FetchValues implements Label {
   DIRECT("Direct") {
      public LogMinerQueue openQueue(LogMinerResultSetWrapper resultSet, int overflow) {
         return new LogMinerResultSetQueue(resultSet);
      }
   },
   MEMORY_QUEUE("Queue in Memory") {
      public LogMinerQueue openQueue(LogMinerResultSetWrapper resultSet, int overflow) {
         return new LogMinerMemoryQueue();
      }
   },
   DISK_QUEUE("Queue on Disk") {
      public LogMinerQueue openQueue(LogMinerResultSetWrapper resultSet, int overflow) throws IOException {
         return new LogMinerDiskQueue();
      }
   },
   MEMORY_OVERFLOW_DISK("Queue in Memory with Overflow on Disk") {
      public LogMinerQueue openQueue(LogMinerResultSetWrapper resultSet, int overflow) throws IOException {
         return new LogMinerMemoryOverflowDiskQueue(overflow);
      }
   };

   private final String label;

   private FetchValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   public abstract LogMinerQueue openQueue(LogMinerResultSetWrapper var1, int var2) throws IOException;

   // $FF: synthetic method
   private static FetchValues[] $values() {
      return new FetchValues[]{DIRECT, MEMORY_QUEUE, DISK_QUEUE, MEMORY_OVERFLOW_DISK};
   }

   // $FF: synthetic method
   FetchValues(String x2, Object x3) {
      this(x2);
   }
}
