package com.streamsets.pipeline.stage.destination.definitions;

import com.streamsets.stage.config.definitions.ColumnType;

public enum DatabricksColumnType implements ColumnType {
   TINYINT,
   SMALLINT,
   INT,
   BIGINT,
   FLOAT,
   DOUBLE,
   DECIMAL,
   STRING,
   BINARY,
   BOOLEAN,
   TIMESTAMP,
   DATE;

   public static ColumnType parse(String name) {
      try {
         return name.toUpperCase().startsWith("DECIMAL(") ? DECIMAL : valueOf(name);
      } catch (IllegalArgumentException var2) {
         return null;
      }
   }

   // $FF: synthetic method
   private static DatabricksColumnType[] $values() {
      return new DatabricksColumnType[]{TINYINT, SMALLINT, INT, BIGINT, FLOAT, DOUBLE, DECIMAL, STRING, BINARY, BOOLEAN, TIMESTAMP, DATE};
   }
}
