package com.streamsets.pipeline.lib.rabbitmq.config;

import com.streamsets.pipeline.api.Label;

public enum ExchangeType implements Label {
   DIRECT("Direct", "direct"),
   FANOUT("Fanout", "fanout"),
   TOPIC("Topic", "topic");

   private final String label;
   private final String value;

   private ExchangeType(String label, String value) {
      this.label = label;
      this.value = value;
   }

   public String getLabel() {
      return this.label;
   }

   public String getValue() {
      return this.value;
   }

   // $FF: synthetic method
   private static ExchangeType[] $values() {
      return new ExchangeType[]{DIRECT, FANOUT, TOPIC};
   }
}
