package com.streamsets.pipeline.lib.jdbc.parser.sql;

public enum LobType {
   BLOB("BLOB", "EMPTY_BLOB()"),
   CLOB("CLOB", "EMPTY_CLOB()");

   private final String name;
   private final String emptyValue;

   private LobType(String name, String emptyValue) {
      this.name = name;
      this.emptyValue = emptyValue;
   }

   static LobType fromString(String lobType) {
      LobType result = null;
      switch (lobType.toUpperCase()) {
         case "BLOB":
            result = BLOB;
            break;
         case "CLOB":
            result = CLOB;
      }

      return result;
   }

   public String getName() {
      return this.name;
   }

   public String getEmptyValue() {
      return this.emptyValue;
   }

   // $FF: synthetic method
   private static LobType[] $values() {
      return new LobType[]{BLOB, CLOB};
   }
}
