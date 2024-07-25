package com.streamsets.pipeline.stage.destination.jms;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import java.util.List;

public interface JmsMessageProducer {
   List init(Target.Context var1);

   int put(Batch var1) throws StageException;

   void commit() throws StageException;

   void rollback() throws StageException;

   void close();
}
