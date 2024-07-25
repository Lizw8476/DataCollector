package com.streamsets.pipeline.lib.connection.rabbitmq;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum RabbitConnectionGroups implements Label {
   RABBITMQ("RabbitMQ"),
   CREDENTIALS("Credentials"),
   TLS("TLS");

   private final String label;

   private RabbitConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static RabbitConnectionGroups[] $values() {
      return new RabbitConnectionGroups[]{RABBITMQ, CREDENTIALS, TLS};
   }
}
