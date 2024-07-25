package com.streamsets.pipeline.stage.origin.mysql;

import com.github.shyiko.mysql.binlog.event.deserialization.ColumnType;
import java.util.HashMap;
import java.util.Map;

public class ColumnTypeConverter {
   private static final Map COLUMN_TYPE_TO_MYSQL_TYPE = new HashMap();

   public static String getMySQLType(ColumnType columnType) {
      return (String)COLUMN_TYPE_TO_MYSQL_TYPE.get(columnType);
   }

   static {
      COLUMN_TYPE_TO_MYSQL_TYPE.put(ColumnType.DECIMAL, "decimal");
      COLUMN_TYPE_TO_MYSQL_TYPE.put(ColumnType.TINY, "tinyint");
      COLUMN_TYPE_TO_MYSQL_TYPE.put(ColumnType.SHORT, "smallint");
      COLUMN_TYPE_TO_MYSQL_TYPE.put(ColumnType.LONG, "int");
      COLUMN_TYPE_TO_MYSQL_TYPE.put(ColumnType.FLOAT, "float");
      COLUMN_TYPE_TO_MYSQL_TYPE.put(ColumnType.DOUBLE, "double");
      COLUMN_TYPE_TO_MYSQL_TYPE.put(ColumnType.NULL, null);
      COLUMN_TYPE_TO_MYSQL_TYPE.put(ColumnType.TIMESTAMP, "timestamp");
      COLUMN_TYPE_TO_MYSQL_TYPE.put(ColumnType.LONGLONG, "bigint");
      COLUMN_TYPE_TO_MYSQL_TYPE.put(ColumnType.INT24, "mediumint");
      COLUMN_TYPE_TO_MYSQL_TYPE.put(ColumnType.DATE, "date");
      COLUMN_TYPE_TO_MYSQL_TYPE.put(ColumnType.TIME, "time");
      COLUMN_TYPE_TO_MYSQL_TYPE.put(ColumnType.DATETIME, "datetime");
      COLUMN_TYPE_TO_MYSQL_TYPE.put(ColumnType.YEAR, "year");
      COLUMN_TYPE_TO_MYSQL_TYPE.put(ColumnType.NEWDATE, "date");
      COLUMN_TYPE_TO_MYSQL_TYPE.put(ColumnType.VARCHAR, "varchar");
      COLUMN_TYPE_TO_MYSQL_TYPE.put(ColumnType.BIT, "bit");
      COLUMN_TYPE_TO_MYSQL_TYPE.put(ColumnType.TIMESTAMP_V2, "timestamp");
      COLUMN_TYPE_TO_MYSQL_TYPE.put(ColumnType.DATETIME_V2, "datetime");
      COLUMN_TYPE_TO_MYSQL_TYPE.put(ColumnType.TIME_V2, "time");
      COLUMN_TYPE_TO_MYSQL_TYPE.put(ColumnType.JSON, "json");
      COLUMN_TYPE_TO_MYSQL_TYPE.put(ColumnType.NEWDECIMAL, "decimal");
      COLUMN_TYPE_TO_MYSQL_TYPE.put(ColumnType.ENUM, "enum");
      COLUMN_TYPE_TO_MYSQL_TYPE.put(ColumnType.SET, "set");
      COLUMN_TYPE_TO_MYSQL_TYPE.put(ColumnType.TINY_BLOB, "tinyblob");
      COLUMN_TYPE_TO_MYSQL_TYPE.put(ColumnType.MEDIUM_BLOB, "mediumblob");
      COLUMN_TYPE_TO_MYSQL_TYPE.put(ColumnType.LONG_BLOB, "longblob");
      COLUMN_TYPE_TO_MYSQL_TYPE.put(ColumnType.BLOB, "blob");
      COLUMN_TYPE_TO_MYSQL_TYPE.put(ColumnType.VAR_STRING, "varchar");
      COLUMN_TYPE_TO_MYSQL_TYPE.put(ColumnType.STRING, "text");
      COLUMN_TYPE_TO_MYSQL_TYPE.put(ColumnType.GEOMETRY, null);
   }
}
