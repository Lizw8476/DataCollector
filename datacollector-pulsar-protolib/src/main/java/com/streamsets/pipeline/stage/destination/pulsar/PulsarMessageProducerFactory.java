package com.streamsets.pipeline.stage.destination.pulsar;

import com.streamsets.pipeline.api.Stage;

public interface PulsarMessageProducerFactory {
   PulsarMessageProducer create(PulsarTargetConfig var1, Stage.Context var2);
}
