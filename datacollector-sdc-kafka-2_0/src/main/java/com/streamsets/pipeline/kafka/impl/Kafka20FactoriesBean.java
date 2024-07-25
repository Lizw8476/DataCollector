package com.streamsets.pipeline.kafka.impl;

import com.streamsets.pipeline.kafka.api.FactoriesBean;
import com.streamsets.pipeline.kafka.api.SdcKafkaConsumerFactory;
import com.streamsets.pipeline.kafka.api.SdcKafkaLowLevelConsumerFactory;
import com.streamsets.pipeline.kafka.api.SdcKafkaProducerFactory;
import com.streamsets.pipeline.kafka.api.SdcKafkaValidationUtilFactory;

public class Kafka20FactoriesBean extends FactoriesBean {
   public SdcKafkaProducerFactory createSdcKafkaProducerFactory() {
      return new Kafka20ProducerFactory();
   }

   public SdcKafkaValidationUtilFactory createSdcKafkaValidationUtilFactory() {
      return new Kafka11ValidationUtilFactory();
   }

   public SdcKafkaConsumerFactory createSdcKafkaConsumerFactory() {
      return new Kafka20ConsumerFactory();
   }

   public SdcKafkaLowLevelConsumerFactory createSdcKafkaLowLevelConsumerFactory() {
      return new Kafka09LowLevelConsumerFactory();
   }
}
