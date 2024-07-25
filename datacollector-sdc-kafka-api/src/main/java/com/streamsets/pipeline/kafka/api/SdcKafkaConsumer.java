package com.streamsets.pipeline.kafka.api;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import java.util.List;

public interface SdcKafkaConsumer {
   void validate(List var1, Stage.Context var2);

   void init() throws StageException;

   void destroy();

   void commit();

   MessageAndOffset read() throws StageException;

   String getVersion();
}
