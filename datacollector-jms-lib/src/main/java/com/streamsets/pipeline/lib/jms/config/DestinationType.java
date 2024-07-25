package com.streamsets.pipeline.lib.jms.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum DestinationType implements Label {
   UNKNOWN("Unknown"),
   QUEUE("Queue"),
   TOPIC("Topic");

   private final String label;

   private DestinationType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static DestinationType[] $values() {
      return new DestinationType[]{UNKNOWN, QUEUE, TOPIC};
   }
}
