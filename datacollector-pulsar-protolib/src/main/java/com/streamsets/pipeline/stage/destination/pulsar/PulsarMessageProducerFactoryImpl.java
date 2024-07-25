package com.streamsets.pipeline.stage.destination.pulsar;

import com.streamsets.pipeline.api.Stage;

public class PulsarMessageProducerFactoryImpl implements PulsarMessageProducerFactory {
   public PulsarMessageProducer create(PulsarTargetConfig pulsarTargetConfig, Stage.Context context) {
      return new PulsarMessageProducerImpl(pulsarTargetConfig, context);
   }
}
