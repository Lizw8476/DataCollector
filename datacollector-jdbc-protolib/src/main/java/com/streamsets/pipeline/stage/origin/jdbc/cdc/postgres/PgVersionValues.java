package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres;

import com.streamsets.pipeline.api.Label;

public enum PgVersionValues implements Label {
   NINEFOUR("9.4"),
   NINESIX("9.6"),
   TENZERO("10.0");

   private final String label;

   private PgVersionValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static PgVersionValues[] $values() {
      return new PgVersionValues[]{NINEFOUR, NINESIX, TENZERO};
   }
}
