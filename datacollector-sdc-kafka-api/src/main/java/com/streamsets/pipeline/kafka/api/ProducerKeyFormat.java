package com.streamsets.pipeline.kafka.api;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum ProducerKeyFormat implements Label {
   STRING("String"),
   AVRO("Avro");

   private final String label;

   private ProducerKeyFormat(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static ProducerKeyFormat[] $values() {
      return new ProducerKeyFormat[]{STRING, AVRO};
   }
}
