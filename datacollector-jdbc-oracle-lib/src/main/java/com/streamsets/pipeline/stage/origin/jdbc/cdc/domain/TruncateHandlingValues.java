package com.streamsets.pipeline.stage.origin.jdbc.cdc.domain;

import com.streamsets.pipeline.api.Label;

public enum TruncateHandlingValues implements Label {
   RECORD("As Record"),
   EVENT("As Event"),
   BOTH("As Record and Event"),
   IGNORE("Ignore");

   private final String label;

   private TruncateHandlingValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static TruncateHandlingValues[] $values() {
      return new TruncateHandlingValues[]{RECORD, EVENT, BOTH, IGNORE};
   }
}
