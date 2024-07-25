package com.streamsets.pipeline.stage.origin.pulsar;

import com.streamsets.pipeline.lib.pulsar.PulsarMessageConverter;
import com.streamsets.pipeline.stage.origin.lib.BasicConfig;

public interface PulsarMessageConsumerFactory {
   PulsarMessageConsumer create(BasicConfig var1, PulsarSourceConfig var2, PulsarMessageConverter var3);
}
