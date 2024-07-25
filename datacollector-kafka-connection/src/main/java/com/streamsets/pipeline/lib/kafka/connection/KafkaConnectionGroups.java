package com.streamsets.pipeline.lib.kafka.connection;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum KafkaConnectionGroups implements Label {
   KAFKA("Kafka"),
   SECURITY("Security");

   private final String label;

   private KafkaConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static KafkaConnectionGroups[] $values() {
      return new KafkaConnectionGroups[]{KAFKA, SECURITY};
   }
}
