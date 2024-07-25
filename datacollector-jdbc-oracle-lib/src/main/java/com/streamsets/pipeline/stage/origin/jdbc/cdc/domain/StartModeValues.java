package com.streamsets.pipeline.stage.origin.jdbc.cdc.domain;

import com.streamsets.pipeline.api.Label;

public enum StartModeValues implements Label {
   CURRENT("From Current Change/Instant"),
   CHANGE("From Specified Change"),
   INSTANT("From Specified Instant");

   private final String label;

   private StartModeValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static StartModeValues[] $values() {
      return new StartModeValues[]{CURRENT, CHANGE, INSTANT};
   }
}
