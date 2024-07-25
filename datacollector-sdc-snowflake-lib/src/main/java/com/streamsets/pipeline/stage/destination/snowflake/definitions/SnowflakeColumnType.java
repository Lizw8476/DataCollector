package com.streamsets.pipeline.stage.destination.snowflake.definitions;

import com.streamsets.stage.config.definitions.ColumnType;

public enum SnowflakeColumnType implements ColumnType {
   ARRAY,
   BOOLEAN,
   CHAR,
   FLOAT,
   NUMBER,
   DECIMAL,
   DOUBLE,
   DATE,
   TIMESTAMP_NTZ,
   TIME,
   VARCHAR,
   BINARY,
   VARIANT,
   TIMESTAMP_TZ,
   GEOGRAPHY;

   public static ColumnType parse(String name) {
      try {
         return valueOf(name);
      } catch (IllegalArgumentException var2) {
         return null;
      }
   }

   // $FF: synthetic method
   private static SnowflakeColumnType[] $values() {
      return new SnowflakeColumnType[]{ARRAY, BOOLEAN, CHAR, FLOAT, NUMBER, DECIMAL, DOUBLE, DATE, TIMESTAMP_NTZ, TIME, VARCHAR, BINARY, VARIANT, TIMESTAMP_TZ, GEOGRAPHY};
   }
}
