package com.streamsets.pipeline.lib.datawarehouse.sql.table.type;

public enum ColumnType {
   BIGINT("BIGINT"),
   BINARY("BINARY"),
   BIT("BIT"),
   CHAR("CHAR"),
   DATE("DATE"),
   DATETIME("DATETIME"),
   DATETIME2("DATETIME2"),
   DATETIMEOFFSET("DATETIMEOFFSET"),
   DECIMAL("DECIMAL"),
   FLOAT("FLOAT"),
   IMAGE("IMAGE"),
   INT("INT"),
   MONEY("MONEY"),
   NCHAR("NCHAR"),
   NVARCHAR("NVARCHAR"),
   NTEXT("NTEXT"),
   NUMERIC("NUMERIC"),
   REAL("REAL"),
   SMALLINT("SMALLINT"),
   SMALLDATETIME("SMALLDATETIME"),
   SMALLMONEY("SMALLMONEY"),
   TEXT("TEXT"),
   TIME("TIME"),
   TINYINT("TINYINT"),
   VARBINARY("VARBINARY"),
   VARCHAR("VARCHAR(200)"),
   XML("XML");

   private final String name;

   private ColumnType(String name) {
      this.name = name;
   }

   public static ColumnType parse(String name) {
      try {
         return valueOf(name);
      } catch (IllegalArgumentException var2) {
         return null;
      }
   }

   // $FF: synthetic method
   private static ColumnType[] $values() {
      return new ColumnType[]{BIGINT, BINARY, BIT, CHAR, DATE, DATETIME, DATETIME2, DATETIMEOFFSET, DECIMAL, FLOAT, IMAGE, INT, MONEY, NCHAR, NVARCHAR, NTEXT, NUMERIC, REAL, SMALLINT, SMALLDATETIME, SMALLMONEY, TEXT, TIME, TINYINT, VARBINARY, VARCHAR, XML};
   }
}
