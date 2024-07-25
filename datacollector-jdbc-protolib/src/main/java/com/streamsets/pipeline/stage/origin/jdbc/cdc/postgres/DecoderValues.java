package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres;

import com.streamsets.pipeline.api.Label;

public enum DecoderValues implements Label {
   WAL2JSON("wal2json");

   private final String label;

   private DecoderValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static DecoderValues[] $values() {
      return new DecoderValues[]{WAL2JSON};
   }
}
