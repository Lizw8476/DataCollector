package com.streamsets.pipeline.stage.origin.jdbc.cdc.domain;

import com.streamsets.pipeline.api.Label;

public enum UnsupportedColumnValues implements Label {
   KEEP("Keep Column with Raw Value"),
   NULL("Keep Column with Null Value"),
   DROP("Drop Column");

   private final String label;

   private UnsupportedColumnValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static UnsupportedColumnValues[] $values() {
      return new UnsupportedColumnValues[]{KEEP, NULL, DROP};
   }
}
