package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.companion;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.LogMinerRecord;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.LogMinerResultSetWrapper;
import java.io.IOException;
import java.sql.SQLException;

public class LogMinerResultSetQueue implements LogMinerQueue {
   private final LogMinerResultSetWrapper resultset;
   private LogMinerRecord last;

   public LogMinerResultSetQueue(LogMinerResultSetWrapper base) {
      this.resultset = base;
   }

   public boolean offer(LogMinerRecord logMinerRecord) throws SQLException {
      throw new UnsupportedOperationException("Placing records in queue is not supported for result set backed queues.");
   }

   public LogMinerRecord poll() throws SQLException {
      return this.resultset.next() ? this.resultset.getRecord() : null;
   }

   public void close() throws IOException, SQLException {
      this.resultset.close();
   }

   public int top() {
      return -1;
   }

   public LogMinerRecord getLast() {
      return this.last;
   }

   public void setLast(LogMinerRecord last) {
      this.last = last;
   }
}
