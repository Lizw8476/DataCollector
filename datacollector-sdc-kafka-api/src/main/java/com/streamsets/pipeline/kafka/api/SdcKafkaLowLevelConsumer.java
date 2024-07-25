package com.streamsets.pipeline.kafka.api;

import com.streamsets.pipeline.api.StageException;
import java.util.List;

public interface SdcKafkaLowLevelConsumer {
   void init() throws StageException;

   void destroy();

   long getOffsetToRead(boolean var1) throws StageException;

   List read(long var1) throws StageException;

   String getVersion();
}
