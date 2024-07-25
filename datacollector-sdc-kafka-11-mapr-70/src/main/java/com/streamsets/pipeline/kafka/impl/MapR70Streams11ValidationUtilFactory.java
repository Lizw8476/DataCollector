package com.streamsets.pipeline.kafka.impl;

import com.streamsets.pipeline.kafka.api.SdcKafkaValidationUtilFactory;

public class MapR70Streams11ValidationUtilFactory extends SdcKafkaValidationUtilFactory {
   public MapR70StreamsValidationUtil11 create(boolean overrideConfigurations) {
      return new MapR70StreamsValidationUtil11(overrideConfigurations);
   }
}
