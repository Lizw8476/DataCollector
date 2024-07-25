package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.companion;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.LogMinerRecord;
import java.io.IOException;
import java.sql.SQLException;

public class LogMinerMemoryOverflowDiskQueue implements LogMinerQueue {
   private LogMinerMemoryQueue memoryQueue = new LogMinerMemoryQueue();
   private LogMinerDiskQueue diskQueue = null;
   private int overflowSize = -1;
   private int queueSize = 0;
   private boolean writeOverflow = false;
   private boolean readOverflow = false;
   private int records = 0;
   private LogMinerRecord last;

   public LogMinerMemoryOverflowDiskQueue(int overflowSize) throws IOException {
      this.overflowSize = overflowSize == -1 ? Integer.MAX_VALUE : overflowSize;
   }

   public boolean offer(LogMinerRecord logMinerRecord) throws SQLException, IOException {
      ++this.records;
      ++this.queueSize;
      if (this.queueSize > this.overflowSize) {
         this.writeOverflow = true;
         if (this.diskQueue == null) {
            this.diskQueue = new LogMinerDiskQueue();
         }

         return this.diskQueue.offer(logMinerRecord);
      } else {
         return this.memoryQueue.offer(logMinerRecord);
      }
   }

   public LogMinerRecord poll() throws SQLException {
      LogMinerRecord logMinerRecord;
      if (this.readOverflow) {
         if (this.writeOverflow) {
            logMinerRecord = this.diskQueue.poll();
         } else {
            logMinerRecord = this.memoryQueue.poll();
         }
      } else if (this.writeOverflow) {
         logMinerRecord = this.memoryQueue.poll();
         if (logMinerRecord == null) {
            this.readOverflow = true;
            logMinerRecord = this.diskQueue.poll();
         }
      } else {
         logMinerRecord = this.memoryQueue.poll();
      }

      return logMinerRecord;
   }

   public void close() throws SQLException, IOException {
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

   public LogMinerRecord getLast() {
      return this.last;
   }

   public void setLast(LogMinerRecord last) {
      this.last = last;
   }
}
