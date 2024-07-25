package com.streamsets.pipeline.stage.origin.jdbc.cdc.domain;

import com.streamsets.pipeline.api.Label;

public enum WindowModeValues implements Label {
   CHANGE("Amount of Changes"),
   TIME("Amount of Time");

   private final String label;

   private WindowModeValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static WindowModeValues[] $values() {
      return new WindowModeValues[]{CHANGE, TIME};
   }
}
