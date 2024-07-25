package com.streamsets.pipeline.stage.origin.jdbc.cdc.storage.queue;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table.LogMinerContent;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.DatabaseLanguage;
import java.io.IOException;

public class LogMinerContentQueueMemoryOverflowDisk implements LogMinerContentQueue {
   private DatabaseLanguage databaseLanguage;
   private LogMinerContentQueueMemory memoryQueue;
   private LogMinerContentQueueDisk diskQueue;
   private int overflowSize = -1;
   private int queueSize = 0;
   private boolean writeOverflow = false;
   private boolean readOverflow = false;
   private int records = 0;
   private LogMinerContent last = null;

   public LogMinerContentQueueMemoryOverflowDisk(DatabaseLanguage databaseLanguage, int overflowSize) throws IOException {
      this.databaseLanguage = databaseLanguage;
      this.memoryQueue = new LogMinerContentQueueMemory(databaseLanguage);
      this.diskQueue = null;
      this.overflowSize = overflowSize == -1 ? Integer.MAX_VALUE : overflowSize;
   }

   public boolean offer(LogMinerContent logMinerContent) throws IOException {
      ++this.records;
      ++this.queueSize;
      if (this.queueSize > this.overflowSize) {
         this.writeOverflow = true;
         if (this.diskQueue == null) {
            this.diskQueue = new LogMinerContentQueueDisk(this.databaseLanguage);
         }

         return this.diskQueue.offer(logMinerContent);
      } else {
         return this.memoryQueue.offer(logMinerContent);
      }
   }

   public LogMinerContent poll() {
      LogMinerContent logMinerContent;
      if (this.readOverflow) {
         if (this.writeOverflow) {
            logMinerContent = this.diskQueue.poll();
         } else {
            logMinerContent = this.memoryQueue.poll();
         }
      } else if (this.writeOverflow) {
         logMinerContent = this.memoryQueue.poll();
         if (logMinerContent == null) {
            this.readOverflow = true;
            logMinerContent = this.diskQueue.poll();
         }
      } else {
         logMinerContent = this.memoryQueue.poll();
      }

      return logMinerContent;
   }

   public void close() throws IOException {
      if (this.memoryQueue != null) {
         this.memoryQueue.close();
         this.memoryQueue = null;
      }

      if (this.diskQueue != null) {
         this.diskQueue.close();
         this.diskQueue = null;
      }

   }

   public int top() {
      return this.records;
   }

   public int topMemory() {
      return this.memoryQueue == null ? -1 : this.memoryQueue.top();
   }

   public int topDisk() {
      return this.diskQueue == null ? -1 : this.diskQueue.top();
   }

   public LogMinerContent getLast() {
      return this.last;
   }

   public void setLast(LogMinerContent last) {
      this.last = last;
   }
}
