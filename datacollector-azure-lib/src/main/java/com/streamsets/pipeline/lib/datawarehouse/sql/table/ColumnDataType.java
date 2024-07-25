package com.streamsets.pipeline.lib.datawarehouse.sql.table;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum ColumnDataType implements Label {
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
   VARCHAR("VARCHAR"),
   XML("XML");

   private String label;

   private ColumnDataType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static ColumnDataType[] $values() {
      return new ColumnDataType[]{BIGINT, BINARY, BIT, CHAR, DATE, DATETIME, DATETIME2, DATETIMEOFFSET, DECIMAL, FLOAT, IMAGE, INT, MONEY, NCHAR, NVARCHAR, NTEXT, NUMERIC, REAL, SMALLINT, SMALLDATETIME, SMALLMONEY, TEXT, TIME, TINYINT, VARBINARY, VARCHAR, XML};
   }
}
