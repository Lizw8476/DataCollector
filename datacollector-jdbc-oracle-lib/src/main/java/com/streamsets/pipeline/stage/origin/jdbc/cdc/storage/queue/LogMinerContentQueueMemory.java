package com.streamsets.pipeline.stage.origin.jdbc.cdc.storage.queue;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table.LogMinerContent;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.DatabaseLanguage;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Queue;

public class LogMinerContentQueueMemory implements LogMinerContentQueue {
   private final Queue queue;
   private int records = 0;
   private LogMinerContent last = null;

   public LogMinerContentQueueMemory(DatabaseLanguage databaseLanguage) {
      this.queue = new ArrayDeque(databaseLanguage == DatabaseLanguage.DML ? '切' : 64);
   }

   public boolean offer(LogMinerContent logMinerContent) {
      ++this.records;
      return this.queue.offer(logMinerContent);
   }

   public LogMinerContent poll() {
      return (LogMinerContent)this.queue.poll();
   }

   public void close() throws IOException {
      this.queue.clear();
   }

   public int top() {
      return this.records;
   }

   public LogMinerContent getLast() {
      return this.last;
   }

   public void setLast(LogMinerContent last) {
      this.last = last;
   }
}
