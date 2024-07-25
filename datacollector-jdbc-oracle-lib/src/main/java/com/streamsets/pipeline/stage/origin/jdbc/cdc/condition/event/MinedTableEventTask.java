package com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.event;

public enum MinedTableEventTask {
   LOADED("STARTUP", "mined-table-loaded"),
   CREATED("CREATE", "mined-table-created"),
   ALTERED("ALTER", "mined-table-altered"),
   DROPPED("DROP", "mined-table-dropped"),
   TRUNCATED("TRUNCATE", "mined-table-truncated");

   private final String basic;
   private final String rich;

   private MinedTableEventTask(String basic, String rich) {
      this.basic = basic;
      this.rich = rich;
   }

   public String getBasic() {
      return this.basic;
   }

   public String getRich() {
      return this.rich;
   }

   // $FF: synthetic method
   private static MinedTableEventTask[] $values() {
      return new MinedTableEventTask[]{LOADED, CREATED, ALTERED, DROPPED, TRUNCATED};
   }
}
