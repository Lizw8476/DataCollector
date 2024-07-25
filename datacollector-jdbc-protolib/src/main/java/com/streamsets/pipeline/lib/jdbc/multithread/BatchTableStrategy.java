package com.streamsets.pipeline.lib.jdbc.multithread;

import com.streamsets.pipeline.api.Label;

public enum BatchTableStrategy implements Label {
   SWITCH_TABLES("Switch Tables"),
   PROCESS_ALL_AVAILABLE_ROWS_FROM_TABLE("Process All Available Rows From the Table");

   private final String label;

   private BatchTableStrategy(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static BatchTableStrategy[] $values() {
      return new BatchTableStrategy[]{SWITCH_TABLES, PROCESS_ALL_AVAILABLE_ROWS_FROM_TABLE};
   }
}
