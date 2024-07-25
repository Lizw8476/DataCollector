package com.streamsets.pipeline.kafka.impl;

import com.streamsets.pipeline.kafka.api.SdcKafkaValidationUtil;

public class KafkaValidationUtil11 extends KafkaValidationUtil09 implements SdcKafkaValidationUtil {
   private static final String KAFKA_VERSION = "0.11";

   KafkaValidationUtil11(boolean overrideConfigurations) {
      super(overrideConfigurations);
   }

   public String getVersion() {
      return "0.11";
   }

   protected boolean isProvideKeytabSupported() {
      return true;
   }
}
