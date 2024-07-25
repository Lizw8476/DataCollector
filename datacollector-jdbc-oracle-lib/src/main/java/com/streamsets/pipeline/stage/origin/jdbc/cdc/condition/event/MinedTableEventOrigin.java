package com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.event;

public enum MinedTableEventOrigin {
   CATALOG("catalog"),
   LOG("log"),
   TRACKING("tracking"),
   OFFSET("offset");

   private final String origin;

   private MinedTableEventOrigin(String origin) {
      this.origin = origin;
   }

   public String getOrigin() {
      return this.origin;
   }

   // $FF: synthetic method
   private static MinedTableEventOrigin[] $values() {
      return new MinedTableEventOrigin[]{CATALOG, LOG, TRACKING, OFFSET};
   }
}
