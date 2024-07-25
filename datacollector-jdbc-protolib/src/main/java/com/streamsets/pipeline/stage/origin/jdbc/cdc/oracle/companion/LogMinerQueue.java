package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.companion;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.LogMinerRecord;
import java.io.IOException;
import java.sql.SQLException;

public interface LogMinerQueue {
   boolean offer(LogMinerRecord var1) throws SQLException, IOException;

   LogMinerRecord poll() throws SQLException;

   void close() throws IOException, SQLException;

   int top();

   LogMinerRecord getLast();

   void setLast(LogMinerRecord var1);
}
