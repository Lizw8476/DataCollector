package com.streamsets.pipeline.stage.destination.kinesis;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum PartitionStrategy implements Label {
   /** @deprecated */
   @Deprecated
   ROUND_ROBIN("Round Robin"),
   RANDOM("Random"),
   EXPRESSION("Expression");

   private final String label;

   private PartitionStrategy(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static PartitionStrategy[] $values() {
      return new PartitionStrategy[]{ROUND_ROBIN, RANDOM, EXPRESSION};
   }
}
