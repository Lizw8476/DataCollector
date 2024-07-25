package com.streamsets.pipeline.stage.lib.common.snowflake;

import com.streamsets.pipeline.api.Label;

public enum SnowflakeHeader implements Label {
   DATABASE("snowflake.db"),
   SCHEMA("snowflake.schema"),
   TABLE("snowflake.table");

   private final String label;

   private SnowflakeHeader(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static SnowflakeHeader[] $values() {
      return new SnowflakeHeader[]{DATABASE, SCHEMA, TABLE};
   }
}
