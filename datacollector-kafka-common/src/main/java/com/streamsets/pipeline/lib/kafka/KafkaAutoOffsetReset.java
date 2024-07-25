package com.streamsets.pipeline.lib.kafka;

import com.streamsets.pipeline.api.Label;

public enum KafkaAutoOffsetReset implements Label {
   EARLIEST("Earliest"),
   LATEST("Latest"),
   NONE("None"),
   TIMESTAMP("Timestamp");

   private final String label;

   private KafkaAutoOffsetReset(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static KafkaAutoOffsetReset[] $values() {
      return new KafkaAutoOffsetReset[]{EARLIEST, LATEST, NONE, TIMESTAMP};
   }
}
