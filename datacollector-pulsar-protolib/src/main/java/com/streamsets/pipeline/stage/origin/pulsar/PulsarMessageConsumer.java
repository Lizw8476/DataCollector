package com.streamsets.pipeline.stage.origin.pulsar;

import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Source;
import java.util.List;

public interface PulsarMessageConsumer {
   List init(Source.Context var1);

   int take(BatchMaker var1, Source.Context var2, int var3);

   void ack();

   void close();
}
