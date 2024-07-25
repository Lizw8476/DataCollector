package com.streamsets.pipeline.lib.rabbitmq.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   RABBITMQ("RabbitMQ"),
   CREDENTIALS("Credentials"),
   QUEUE("Queue"),
   EXCHANGE("Exchange"),
   TLS("TLS"),
   ADVANCED("Advanced"),
   DATA_FORMAT("Data Format");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{RABBITMQ, CREDENTIALS, QUEUE, EXCHANGE, TLS, ADVANCED, DATA_FORMAT};
   }
}
