package com.streamsets.pipeline.kafka.api;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum PartitionStrategy implements Label {
   RANDOM("Random"),
   ROUND_ROBIN("Round Robin"),
   EXPRESSION("Expression"),
   DEFAULT("Default");

   private final String label;

   private PartitionStrategy(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static PartitionStrategy[] $values() {
      return new PartitionStrategy[]{RANDOM, ROUND_ROBIN, EXPRESSION, DEFAULT};
   }
}
