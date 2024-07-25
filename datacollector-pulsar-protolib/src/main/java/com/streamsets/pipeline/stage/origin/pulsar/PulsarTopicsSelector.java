package com.streamsets.pipeline.stage.origin.pulsar;

import com.streamsets.pipeline.api.Label;

public enum PulsarTopicsSelector implements Label {
   SINGLE_TOPIC("Single Topic"),
   TOPICS_LIST("Topics List"),
   TOPICS_PATTERN("Topics Pattern");

   private final String label;

   private PulsarTopicsSelector(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static PulsarTopicsSelector[] $values() {
      return new PulsarTopicsSelector[]{SINGLE_TOPIC, TOPICS_LIST, TOPICS_PATTERN};
   }
}
