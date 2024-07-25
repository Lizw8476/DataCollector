package com.streamsets.pipeline.kafka.impl;

import com.google.common.net.HostAndPort;
import com.streamsets.pipeline.kafka.api.LowLevelConsumerFactorySettings;
import com.streamsets.pipeline.kafka.api.SdcKafkaLowLevelConsumer;
import com.streamsets.pipeline.kafka.api.SdcKafkaLowLevelConsumerFactory;

public class Kafka09LowLevelConsumerFactory extends SdcKafkaLowLevelConsumerFactory {
   private LowLevelConsumerFactorySettings settings;

   protected void init(LowLevelConsumerFactorySettings settings) {
      this.settings = settings;
   }

   public SdcKafkaLowLevelConsumer create() {
      return new KafkaLowLevelConsumer09(this.settings.getTopic(), this.settings.getPartition(), HostAndPort.fromParts(this.settings.getBrokerHost(), this.settings.getBrokerPort()), this.settings.getMinFetchSize(), this.settings.getMaxFetchSize(), this.settings.getMaxWaitTime(), this.settings.getClientName());
   }
}
