package com.streamsets.pipeline.lib.pulsar;

import com.streamsets.pipeline.stage.origin.lib.BasicConfig;
import com.streamsets.pipeline.stage.origin.pulsar.PulsarMessageConsumer;
import com.streamsets.pipeline.stage.origin.pulsar.PulsarMessageConsumerFactory;
import com.streamsets.pipeline.stage.origin.pulsar.PulsarSourceConfig;

public class PulsarMessageConsumerFactoryImpl implements PulsarMessageConsumerFactory {
   public PulsarMessageConsumer create(BasicConfig basicConfig, PulsarSourceConfig pulsarSourceConfig, PulsarMessageConverter pulsarMessageConverter) {
      return new PulsarMessageConsumerImpl(basicConfig, pulsarSourceConfig, pulsarMessageConverter);
   }
}
