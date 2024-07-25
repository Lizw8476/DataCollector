package com.streamsets.pipeline.kafka.api;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import java.util.List;
import java.util.Map;

public interface SdcKafkaProducer {
   void validate(List var1, Stage.Context var2);

   void init() throws StageException;

   void destroy();

   void enqueueMessage(String var1, Object var2, Object var3);

   void enqueueMessage(String var1, Object var2, Object var3, Map var4);

   List write(Stage.Context var1) throws StageException;

   void clearMessages();

   String getVersion();
}
