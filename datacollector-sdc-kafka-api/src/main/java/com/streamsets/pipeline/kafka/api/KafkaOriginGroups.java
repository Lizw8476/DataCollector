package com.streamsets.pipeline.kafka.api;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum KafkaOriginGroups implements Label {
   KAFKA("Kafka"),
   SECURITY("Security"),
   DATA_FORMAT("Data Format");

   private final String label;

   private KafkaOriginGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static KafkaOriginGroups[] $values() {
      return new KafkaOriginGroups[]{KAFKA, SECURITY, DATA_FORMAT};
   }
}
