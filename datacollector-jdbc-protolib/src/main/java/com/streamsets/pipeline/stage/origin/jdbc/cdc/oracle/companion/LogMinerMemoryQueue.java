package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.companion;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.LogMinerRecord;
import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayDeque;
import java.util.Queue;

public class LogMinerMemoryQueue implements LogMinerQueue {
   private final Queue queue = new ArrayDeque();
   private int records = 0;
   private LogMinerRecord last;

   public boolean offer(LogMinerRecord logMinerRecord) throws SQLException {
      ++this.records;
      return this.queue.offer(logMinerRecord);
   }

   public LogMinerRecord poll() throws SQLException {
      return (LogMinerRecord)this.queue.poll();
   }

   public void close() throws IOException, SQLException {
      this.queue.clear();
   }

   public int top() {
      return this.records;
   }

   public LogMinerRecord getLast() {
      return this.last;
   }

   public void setLast(LogMinerRecord last) {
      this.last = last;
   }
}
