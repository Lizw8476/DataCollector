package com.streamsets.pipeline.kafka.impl;

import com.streamsets.pipeline.kafka.api.SdcKafkaValidationUtilFactory;

public class Kafka09ValidationUtilFactory extends SdcKafkaValidationUtilFactory {
   public KafkaValidationUtil09 create(boolean overrideConfigurations) {
      return new KafkaValidationUtil09(overrideConfigurations);
   }
}
