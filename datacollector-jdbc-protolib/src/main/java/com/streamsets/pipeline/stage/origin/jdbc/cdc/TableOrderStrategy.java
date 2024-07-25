package com.streamsets.pipeline.stage.origin.jdbc.cdc;

import com.streamsets.pipeline.api.Label;

public enum TableOrderStrategy implements Label {
   NONE("None"),
   ALPHABETICAL("Alphabetical");

   private final String label;

   private TableOrderStrategy(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static TableOrderStrategy[] $values() {
      return new TableOrderStrategy[]{NONE, ALPHABETICAL};
   }
}
