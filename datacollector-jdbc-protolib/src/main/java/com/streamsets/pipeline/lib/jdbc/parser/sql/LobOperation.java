package com.streamsets.pipeline.lib.jdbc.parser.sql;

public enum LobOperation {
   ERASE("ERASE"),
   TRIM("TRIM");

   private final String name;

   private LobOperation(String name) {
      this.name = name;
   }

   public String getName() {
      return this.name;
   }

   // $FF: synthetic method
   private static LobOperation[] $values() {
      return new LobOperation[]{ERASE, TRIM};
   }
}
