package com.streamsets.pipeline.kafka.api;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum KafkaDestinationGroups implements Label {
   KAFKA("Kafka"),
   SECURITY("Security"),
   DATA_FORMAT("Data Format"),
   RESPONSE("Response");

   private final String label;

   private KafkaDestinationGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static KafkaDestinationGroups[] $values() {
      return new KafkaDestinationGroups[]{KAFKA, SECURITY, DATA_FORMAT, RESPONSE};
   }
}
