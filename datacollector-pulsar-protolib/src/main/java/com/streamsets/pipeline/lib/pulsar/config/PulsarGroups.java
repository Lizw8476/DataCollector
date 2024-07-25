package com.streamsets.pipeline.lib.pulsar.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum PulsarGroups implements Label {
   PULSAR("Pulsar"),
   SCHEMA("Schema"),
   SECURITY("Security"),
   ADVANCED("Advanced");

   private final String label;

   private PulsarGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static PulsarGroups[] $values() {
      return new PulsarGroups[]{PULSAR, SCHEMA, SECURITY, ADVANCED};
   }
}
