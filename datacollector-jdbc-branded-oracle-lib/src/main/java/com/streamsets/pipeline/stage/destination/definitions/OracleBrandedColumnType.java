package com.streamsets.pipeline.stage.destination.definitions;

import com.streamsets.stage.config.definitions.ColumnType;

public enum OracleBrandedColumnType implements ColumnType {
   VARCHAR2,
   NVARCHAR2,
   VARCHAR,
   NUMBER,
   FLOAT,
   LONG,
   DATE,
   BINARY_FLOAT,
   BINARY_DOUBLE,
   TIMESTAMP,
   TIMESTAMP_WITH_TIME_ZONE,
   TIMESTAMP_WITH_LOCAL_TIME_ZONE,
   INTERVAL_YEAR_TO_MONTH,
   INTERVAL_DAY_TO_SECOND,
   RAW,
   LONG_RAW,
   ROWID,
   UROWID,
   CHAR,
   NCHAR,
   CLOB,
   NCLOB,
   BLOB,
   BFILE,
   GEOMETRY,
   XMLTYPE;

   public String oracleFieldName() {
      String oracleFieldName = this.name();
      return !oracleFieldName.equals("BINARY_FLOAT") && !oracleFieldName.equals("BINARY_DOUBLE") ? oracleFieldName.replaceAll("_", " ") : oracleFieldName;
   }

   public static OracleBrandedColumnType parse(String name) {
      try {
         return valueOf(name);
      } catch (IllegalArgumentException var2) {
         return null;
      }
   }

   // $FF: synthetic method
   private static OracleBrandedColumnType[] $values() {
      return new OracleBrandedColumnType[]{VARCHAR2, NVARCHAR2, VARCHAR, NUMBER, FLOAT, LONG, DATE, BINARY_FLOAT, BINARY_DOUBLE, TIMESTAMP, TIMESTAMP_WITH_TIME_ZONE, TIMESTAMP_WITH_LOCAL_TIME_ZONE, INTERVAL_YEAR_TO_MONTH, INTERVAL_DAY_TO_SECOND, RAW, LONG_RAW, ROWID, UROWID, CHAR, NCHAR, CLOB, NCLOB, BLOB, BFILE, GEOMETRY, XMLTYPE};
   }
}
