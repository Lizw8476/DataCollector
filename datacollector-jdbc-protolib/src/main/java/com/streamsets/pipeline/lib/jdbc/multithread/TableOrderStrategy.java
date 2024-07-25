package com.streamsets.pipeline.lib.jdbc.multithread;

import com.streamsets.pipeline.api.Label;

public enum TableOrderStrategy implements Label {
   NONE("None"),
   ALPHABETICAL("Alphabetical"),
   REFERENTIAL_CONSTRAINTS("Referential Constraints");

   private final String label;

   private TableOrderStrategy(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static TableOrderStrategy[] $values() {
      return new TableOrderStrategy[]{NONE, ALPHABETICAL, REFERENTIAL_CONSTRAINTS};
   }
}
