package com.streamsets.pipeline.kafka.impl;

import com.streamsets.pipeline.kafka.api.PartitionStrategy;
import java.util.Map;

public class KafkaProducer1_0 extends KafkaProducer11 {
   public KafkaProducer1_0(String metadataBrokerList, Map kafkaProducerConfigs, PartitionStrategy partitionStrategy, boolean sendWriteResponse, boolean overrideConfigurations) {
      super(metadataBrokerList, kafkaProducerConfigs, partitionStrategy, sendWriteResponse, overrideConfigurations);
   }
}
