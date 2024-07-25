package com.streamsets.pipeline.lib.pulsar.config;

import com.streamsets.pipeline.api.Label;

public enum PulsarSchemaProducerValues implements Label {
   NO_SCHEMA("No Schema"),
   AUTO_SCHEMA("Auto Schema"),
   USER_SCHEMA("User-defined Schema"),
   RECORD_SCHEMA("Schema in Record Headers");

   private final String label;

   private PulsarSchemaProducerValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static PulsarSchemaProducerValues[] $values() {
      return new PulsarSchemaProducerValues[]{NO_SCHEMA, AUTO_SCHEMA, USER_SCHEMA, RECORD_SCHEMA};
   }
}
