package com.streamsets.datacollector.security.kafka;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum KafkaKeytabErrors implements ErrorCode {
   KAFKA_KEYTAB_01("Unable to store keytab file in disk: {}");

   private final String msg;

   private KafkaKeytabErrors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static KafkaKeytabErrors[] $values() {
      return new KafkaKeytabErrors[]{KAFKA_KEYTAB_01};
   }
}
