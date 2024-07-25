package com.streamsets.pipeline.lib.pulsar.connection;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum PulsarConnectionGroups implements Label {
   PULSAR("Pulsar"),
   SECURITY("Security");

   private final String label;

   private PulsarConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static PulsarConnectionGroups[] $values() {
      return new PulsarConnectionGroups[]{PULSAR, SECURITY};
   }
}
