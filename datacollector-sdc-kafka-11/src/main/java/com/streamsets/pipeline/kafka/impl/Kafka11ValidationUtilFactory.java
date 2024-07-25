package com.streamsets.pipeline.kafka.impl;

import com.streamsets.pipeline.kafka.api.SdcKafkaValidationUtilFactory;

public class Kafka11ValidationUtilFactory extends SdcKafkaValidationUtilFactory {
   public KafkaValidationUtil11 create(boolean overrideConfigurations) {
      return new KafkaValidationUtil11(overrideConfigurations);
   }
}
