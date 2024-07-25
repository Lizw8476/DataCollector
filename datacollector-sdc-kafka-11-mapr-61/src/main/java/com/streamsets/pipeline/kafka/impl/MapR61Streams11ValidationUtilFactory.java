package com.streamsets.pipeline.kafka.impl;

import com.streamsets.pipeline.kafka.api.SdcKafkaValidationUtilFactory;

public class MapR61Streams11ValidationUtilFactory extends SdcKafkaValidationUtilFactory {
   public MapR61StreamsValidationUtil11 create(boolean overrideConfigurations) {
      return new MapR61StreamsValidationUtil11(overrideConfigurations);
   }
}
