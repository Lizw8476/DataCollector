package com.streamsets.pipeline.kafka.impl;

import com.streamsets.pipeline.kafka.api.PartitionStrategy;
import java.util.Map;
import org.apache.kafka.clients.producer.ProducerRecord;

public class KafkaProducer11 extends KafkaProducer09 {
   public KafkaProducer11(String metadataBrokerList, Map kafkaProducerConfigs, PartitionStrategy partitionStrategy, boolean sendWriteResponse, boolean overrideConfigurations) {
      super(metadataBrokerList, kafkaProducerConfigs, partitionStrategy, sendWriteResponse, overrideConfigurations);
   }

   public void enqueueMessage(String topic, Object message, Object messageKey, Map headers) {
      ProducerRecord e = new ProducerRecord(topic, messageKey, message);
      headers.forEach((headerKey, headerValue) -> {
         e.headers().add(headerKey, headerValue);
      });
      this.futureList.add(this.producer.send(e));
   }
}
