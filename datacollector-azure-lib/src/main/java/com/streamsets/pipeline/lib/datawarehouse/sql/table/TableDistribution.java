package com.streamsets.pipeline.lib.datawarehouse.sql.table;

import com.streamsets.pipeline.api.Label;

public enum TableDistribution implements Label {
   NONE("None"),
   SHARDED("Sharded"),
   REPLICATED("Replicated"),
   ROUND_ROBIN("Round Robin");

   private final String label;

   private TableDistribution(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static TableDistribution[] $values() {
      return new TableDistribution[]{NONE, SHARDED, REPLICATED, ROUND_ROBIN};
   }
}
