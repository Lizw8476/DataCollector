package com.streamsets.pipeline.kafka.impl;

import com.streamsets.pipeline.kafka.api.ProducerFactorySettings;
import com.streamsets.pipeline.kafka.api.SdcKafkaProducer;
import com.streamsets.pipeline.kafka.api.SdcKafkaProducerFactory;

public class MapR70Streams11ProducerFactory extends SdcKafkaProducerFactory {
   private ProducerFactorySettings settings;

   protected void init(ProducerFactorySettings settings) {
      this.settings = settings;
   }

   public SdcKafkaProducer create() {
      return new MapR70StreamsProducer11(this.settings.getMetadataBrokerList(), this.settings.getKafkaProducerConfigs(), this.settings.getPartitionStrategy(), this.settings.isSendWriteResponse(), this.settings.getOverrideConfigurations());
   }
}
