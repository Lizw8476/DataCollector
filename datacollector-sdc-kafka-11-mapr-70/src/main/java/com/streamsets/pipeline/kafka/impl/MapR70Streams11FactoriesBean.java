package com.streamsets.pipeline.kafka.impl;

import com.streamsets.pipeline.kafka.api.FactoriesBean;
import com.streamsets.pipeline.kafka.api.SdcKafkaConsumerFactory;
import com.streamsets.pipeline.kafka.api.SdcKafkaLowLevelConsumerFactory;
import com.streamsets.pipeline.kafka.api.SdcKafkaProducerFactory;
import com.streamsets.pipeline.kafka.api.SdcKafkaValidationUtilFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MapR70Streams11FactoriesBean extends FactoriesBean {
   private static final Logger LOG = LoggerFactory.getLogger(MapR70Streams11FactoriesBean.class);

   public SdcKafkaProducerFactory createSdcKafkaProducerFactory() {
      return new MapR70Streams11ProducerFactory();
   }

   public SdcKafkaValidationUtilFactory createSdcKafkaValidationUtilFactory() {
      return new MapR70Streams11ValidationUtilFactory();
   }

   public SdcKafkaConsumerFactory createSdcKafkaConsumerFactory() {
      return new MapR70Streams11ConsumerFactory();
   }

   public SdcKafkaLowLevelConsumerFactory createSdcKafkaLowLevelConsumerFactory() {
      return null;
   }
}
