package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle;

import java.util.Queue;

public interface HashQueue<T> extends Queue<T> {
   T tail();

   void close();

   void completeInserts();
}
