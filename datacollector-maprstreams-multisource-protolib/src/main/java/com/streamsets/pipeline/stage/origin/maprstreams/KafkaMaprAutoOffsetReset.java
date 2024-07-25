package com.streamsets.pipeline.stage.origin.maprstreams;

import com.streamsets.pipeline.api.Label;

public enum KafkaMaprAutoOffsetReset implements Label {
   EARLIEST("Earliest"),
   LATEST("Latest"),
   NONE("None");

   private final String label;

   private KafkaMaprAutoOffsetReset(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static KafkaMaprAutoOffsetReset[] $values() {
      return new KafkaMaprAutoOffsetReset[]{EARLIEST, LATEST, NONE};
   }
}
