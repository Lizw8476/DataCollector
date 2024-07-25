package com.streamsets.pipeline.stage.origin.jdbc.cdc.common;

import com.streamsets.pipeline.api.impl.Utils;

public enum MetadataStatement {
   SELECT_FROM_TABLE("select * from {}.{} where 1 = 0"),
   SELECT_FROM_TABLE_EMPTY_SCHEMA("select * from {} where 1 = 0");

   private final String statement;

   private MetadataStatement(String statement) {
      this.statement = statement;
   }

   public String get(String... parameters) {
      return Utils.format(this.statement, parameters);
   }

   // $FF: synthetic method
   private static MetadataStatement[] $values() {
      return new MetadataStatement[]{SELECT_FROM_TABLE, SELECT_FROM_TABLE_EMPTY_SCHEMA};
   }
}
