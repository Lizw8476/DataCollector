package com.streamsets.pipeline.stage.origin.jdbc.cdc.storage.queue;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.StatementFetchResult;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table.LogMinerContent;
import java.io.IOException;

public interface LogMinerContentQueue {
   boolean offer(LogMinerContent var1) throws IOException;

   LogMinerContent poll() throws IOException;

   default void fetch(StatementFetchResult fetchResult) {
      throw new UnsupportedOperationException();
   }

   void close() throws IOException;

   int top();

   void setLast(LogMinerContent var1);

   LogMinerContent getLast();
}
