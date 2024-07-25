package com.streamsets.pipeline.stage.destination.snowflake.definitions;

public enum ColumnResult {
   NAME(1),
   TYPE(2),
   IS_PRIMARY_KEY(6);

   private final int column;

   private ColumnResult(int column) {
      this.column = column;
   }

   public int get() {
      return this.column;
   }

   // $FF: synthetic method
   private static ColumnResult[] $values() {
      return new ColumnResult[]{NAME, TYPE, IS_PRIMARY_KEY};
   }
}
