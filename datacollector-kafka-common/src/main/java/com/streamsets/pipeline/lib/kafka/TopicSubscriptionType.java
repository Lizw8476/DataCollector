package com.streamsets.pipeline.lib.kafka;

import com.streamsets.pipeline.api.Label;

public enum TopicSubscriptionType implements Label {
   TOPIC_LIST("Topics List"),
   PATTERN("Pattern");

   private final String label;

   private TopicSubscriptionType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static TopicSubscriptionType[] $values() {
      return new TopicSubscriptionType[]{TOPIC_LIST, PATTERN};
   }
}
