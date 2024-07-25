package com.streamsets.pipeline.stage.destination.pulsar;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Target;
import java.util.List;

public interface PulsarMessageProducer {
   List init(Target.Context var1);

   void put(Batch var1);

   void close();
}
