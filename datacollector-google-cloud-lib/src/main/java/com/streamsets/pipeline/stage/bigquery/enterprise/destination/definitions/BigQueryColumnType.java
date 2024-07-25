package com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions;

import com.streamsets.stage.config.definitions.ColumnType;

public enum BigQueryColumnType implements ColumnType {
   INTEGER,
   FLOAT,
   BOOLEAN,
   RECORD,
   INT64,
   FLOAT64,
   BOOL,
   STRUCT,
   GEOGRAPHY,
   STRING,
   BYTES,
   NUMERIC,
   BIGNUMERIC,
   DATE,
   DATETIME,
   TIME,
   TIMESTAMP;

   public static ColumnType parse(String name) {
      return valueOf(name);
   }

   public static boolean matches(ColumnType c1, ColumnType c2) {
      return c1 == c2 || (c1 == INT64 || c1 == INTEGER) && (c2 == INT64 || c2 == INTEGER) || (c1 == FLOAT64 || c1 == FLOAT) && (c2 == FLOAT64 || c2 == FLOAT) || (c1 == BOOL || c1 == BOOLEAN) && (c2 == BOOL || c2 == BOOLEAN);
   }

   public static boolean isNestedType(ColumnType c) {
      return c == STRUCT || c == RECORD;
   }

   // $FF: synthetic method
   private static BigQueryColumnType[] $values() {
      return new BigQueryColumnType[]{INTEGER, FLOAT, BOOLEAN, RECORD, INT64, FLOAT64, BOOL, STRUCT, GEOGRAPHY, STRING, BYTES, NUMERIC, BIGNUMERIC, DATE, DATETIME, TIME, TIMESTAMP};
   }
}
