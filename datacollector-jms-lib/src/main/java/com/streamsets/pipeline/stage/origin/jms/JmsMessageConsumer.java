package com.streamsets.pipeline.stage.origin.jms;

import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import java.util.List;

public interface JmsMessageConsumer {
   List init(Source.Context var1);

   int take(BatchMaker var1, Source.Context var2, int var3, long var4) throws StageException;

   void commit() throws StageException;

   void rollback() throws StageException;

   void close();
}
