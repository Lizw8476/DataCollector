package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle;

import com.streamsets.pipeline.api.Label;

public enum StartValues implements Label {
   LATEST("From Latest Change"),
   DATE("From Date"),
   SCN("From SCN");

   private final String label;

   private StartValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static StartValues[] $values() {
      return new StartValues[]{LATEST, DATE, SCN};
   }
}
