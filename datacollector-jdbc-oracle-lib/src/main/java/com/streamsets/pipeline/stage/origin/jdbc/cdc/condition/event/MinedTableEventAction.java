package com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.event;

public enum MinedTableEventAction {
   INSERT("insert"),
   CHANGE("change"),
   RENAME("rename"),
   REMOVE("remove"),
   CLEAR("clear");

   private final String action;

   private MinedTableEventAction(String action) {
      this.action = action;
   }

   public String getAction() {
      return this.action;
   }

   // $FF: synthetic method
   private static MinedTableEventAction[] $values() {
      return new MinedTableEventAction[]{INSERT, CHANGE, RENAME, REMOVE, CLEAR};
   }
}
