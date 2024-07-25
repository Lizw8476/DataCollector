package com.streamsets.pipeline.lib.pulsar.config;

import com.streamsets.pipeline.api.Label;

public enum PulsarSchemaConsumerValues implements Label {
   NO_SCHEMA("No Schema"),
   AUTO_SCHEMA("Auto Schema"),
   USER_SCHEMA("User-defined Schema");

   private final String label;

   private PulsarSchemaConsumerValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static PulsarSchemaConsumerValues[] $values() {
      return new PulsarSchemaConsumerValues[]{NO_SCHEMA, AUTO_SCHEMA, USER_SCHEMA};
   }
}
