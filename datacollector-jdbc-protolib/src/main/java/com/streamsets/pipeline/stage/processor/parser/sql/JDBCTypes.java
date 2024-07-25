package com.streamsets.pipeline.stage.processor.parser.sql;

import com.streamsets.pipeline.api.Label;

public enum JDBCTypes implements Label {
   BIGINT,
   BINARY,
   LONGVARBINARY,
   VARBINARY,
   BIT,
   BOOLEAN,
   CHAR,
   LONGNVARCHAR,
   LONGVARCHAR,
   NCHAR,
   NVARCHAR,
   VARCHAR,
   DECIMAL,
   NUMERIC,
   DOUBLE,
   FLOAT,
   REAL,
   INTEGER,
   SMALLINT,
   TINYINT,
   DATE,
   TIME,
   TIMESTAMP,
   TIMESTAMP_WITH_TIMEZONE,
   TIMESTAMP_TZ_TYPE,
   TIMESTAMP_LTZ_TYPE,
   OTHER;

   public String getLabel() {
      return this.name();
   }

   // $FF: synthetic method
   private static JDBCTypes[] $values() {
      return new JDBCTypes[]{BIGINT, BINARY, LONGVARBINARY, VARBINARY, BIT, BOOLEAN, CHAR, LONGNVARCHAR, LONGVARCHAR, NCHAR, NVARCHAR, VARCHAR, DECIMAL, NUMERIC, DOUBLE, FLOAT, REAL, INTEGER, SMALLINT, TINYINT, DATE, TIME, TIMESTAMP, TIMESTAMP_WITH_TIMEZONE, TIMESTAMP_TZ_TYPE, TIMESTAMP_LTZ_TYPE, OTHER};
   }
}
