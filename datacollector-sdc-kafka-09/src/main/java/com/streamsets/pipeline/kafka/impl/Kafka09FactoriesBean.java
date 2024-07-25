package com.streamsets.pipeline.kafka.impl;

import com.streamsets.pipeline.kafka.api.FactoriesBean;
import com.streamsets.pipeline.kafka.api.SdcKafkaConsumerFactory;
import com.streamsets.pipeline.kafka.api.SdcKafkaLowLevelConsumerFactory;
import com.streamsets.pipeline.kafka.api.SdcKafkaProducerFactory;
import com.streamsets.pipeline.kafka.api.SdcKafkaValidationUtilFactory;

public class Kafka09FactoriesBean extends FactoriesBean {
   public SdcKafkaProducerFactory createSdcKafkaProducerFactory() {
      return new Kafka09ProducerFactory();
   }

   public SdcKafkaValidationUtilFactory createSdcKafkaValidationUtilFactory() {
      return new Kafka09ValidationUtilFactory();
   }

   public SdcKafkaConsumerFactory createSdcKafkaConsumerFactory() {
      return new Kafka09ConsumerFactory();
   }

   public SdcKafkaLowLevelConsumerFactory createSdcKafkaLowLevelConsumerFactory() {
      return new Kafka09LowLevelConsumerFactory();
   }
}
