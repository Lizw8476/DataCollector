package com.streamsets.pipeline.kafka.impl;

import com.streamsets.pipeline.kafka.api.ConsumerFactorySettings;
import com.streamsets.pipeline.kafka.api.SdcKafkaConsumer;
import com.streamsets.pipeline.kafka.api.SdcKafkaConsumerFactory;

public class MapR70Streams11ConsumerFactory extends SdcKafkaConsumerFactory {
   private ConsumerFactorySettings settings;

   protected void init(ConsumerFactorySettings settings) {
      this.settings = settings;
   }

   public SdcKafkaConsumer create() {
      return new MapR70StreamsConsumer11(this.settings.getBootstrapServers(), this.settings.getTopic(), this.settings.getConsumerGroup(), this.settings.getKafkaConsumerConfigs(), this.settings.getContext(), this.settings.getBatchSize(), this.settings.isTimestampsEnabled(), this.settings.getKafkaAutoOffsetReset(), this.settings.getTimestampToSearchOffsets(), this.settings.getOverrideConfigurations());
   }
}
