package com.streamsets.pipeline.stage.origin.jdbc.cdc.domain;

import com.streamsets.pipeline.api.Label;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.DatabaseLanguage;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.storage.queue.LogMinerContentQueue;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.storage.queue.LogMinerContentQueueDirect;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.storage.queue.LogMinerContentQueueDisk;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.storage.queue.LogMinerContentQueueMemory;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.storage.queue.LogMinerContentQueueMemoryOverflowDisk;
import java.io.IOException;
import java.util.Optional;

public enum FetchValues implements Label {
   DIRECT("Direct") {
      public LogMinerContentQueue openDictionaryQueue(Optional startChange, Optional stopChange, int overflow) {
         return new LogMinerContentQueueMemory(DatabaseLanguage.DDL);
      }

      public LogMinerContentQueue openDataQueue(Optional startChange, Optional stopChange, int overflow) {
         return new LogMinerContentQueueDirect(startChange, stopChange);
      }
   },
   MEMORY_QUEUE("Queue in Memory") {
      public LogMinerContentQueue openDictionaryQueue(Optional startChange, Optional stopChange, int overflow) {
         return new LogMinerContentQueueMemory(DatabaseLanguage.DDL);
      }

      public LogMinerContentQueue openDataQueue(Optional startChange, Optional stopChange, int overflow) {
         return new LogMinerContentQueueMemory(DatabaseLanguage.DML);
      }
   },
   DISK_QUEUE("Queue on Disk") {
      public LogMinerContentQueue openDictionaryQueue(Optional startChange, Optional stopChange, int overflow) throws IOException {
         return new LogMinerContentQueueDisk(DatabaseLanguage.DDL);
      }

      public LogMinerContentQueue openDataQueue(Optional startChange, Optional stopChange, int overflow) throws IOException {
         return new LogMinerContentQueueDisk(DatabaseLanguage.DML);
      }
   },
   MEMORY_OVERFLOW_DISK("Queue in Memory with Overflow on Disk") {
      public LogMinerContentQueue openDictionaryQueue(Optional startChange, Optional stopChange, int overflow) throws IOException {
         return new LogMinerContentQueueMemoryOverflowDisk(DatabaseLanguage.DDL, overflow);
      }

      public LogMinerContentQueue openDataQueue(Optional startChange, Optional stopChange, int overflow) throws IOException {
         return new LogMinerContentQueueMemoryOverflowDisk(DatabaseLanguage.DML, overflow);
      }
   };

   private final String label;

   private FetchValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   public abstract LogMinerContentQueue openDictionaryQueue(Optional var1, Optional var2, int var3) throws IOException;

   public abstract LogMinerContentQueue openDataQueue(Optional var1, Optional var2, int var3) throws IOException;

   // $FF: synthetic method
   private static FetchValues[] $values() {
      return new FetchValues[]{DIRECT, MEMORY_QUEUE, DISK_QUEUE, MEMORY_OVERFLOW_DISK};
   }

   // $FF: synthetic method
   FetchValues(String x2, Object x3) {
      this(x2);
   }
}
