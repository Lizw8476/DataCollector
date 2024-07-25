package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle;

import java.util.Optional;
import java.util.regex.Pattern;

public enum OracleDataType {
   CHARACTER_VARYING(1, "CHARACTER_VARYING", "(?i)CHARACTER VARYING.*", OracleDataTypeCategory.ANSI, OracleDataTypeGroup.CHARACTER, OracleMasterDataType.VARCHAR2, 32767L, 0L, 0L),
   CHARACTER(2, "CHARACTER", "(?i)CHARACTER.*", OracleDataTypeCategory.ANSI, OracleDataTypeGroup.CHARACTER, OracleMasterDataType.CHAR, 2000L, 0L, 0L),
   CHAR_VARYING(3, "CHAR_VARYING", "(?i)CHAR VARYING.*", OracleDataTypeCategory.ANSI, OracleDataTypeGroup.CHARACTER, OracleMasterDataType.VARCHAR2, 32767L, 0L, 0L),
   CHAR(4, "CHAR", "(?i)CHAR.*", OracleDataTypeCategory.BUILT_IN, OracleDataTypeGroup.CHARACTER, OracleMasterDataType.CHAR, 2000L, 0L, 0L),
   INTERVAL_DAY_TO_SECOND(5, "INTERVAL_DAY_TO_SECOND", "(?i)INTERVAL DAY.*TO SECOND.*", OracleDataTypeCategory.BUILT_IN, OracleDataTypeGroup.CALENDAR, null, 11L, 9L, 9L),
   INTERVAL_YEAR_TO_MONTH(6, "INTERVAL_YEAR_TO_MONTH", "(?i)INTERVAL YEAR.*TO MONTH.*", OracleDataTypeCategory.BUILT_IN, OracleDataTypeGroup.CALENDAR, null, 5L, 9L, 0L),
   INTEGER(7, "INTEGER", "(?i)INTEGER.*", OracleDataTypeCategory.ANSI, OracleDataTypeGroup.NUMERIC, OracleMasterDataType.NUMBER, 22L, 38L, 0L),
   INT(8, "INT", "(?i)INT.*", OracleDataTypeCategory.ANSI, OracleDataTypeGroup.NUMERIC, OracleMasterDataType.NUMBER, 22L, 38L, 0L),
   NATIONAL_CHARACTER_VARYING(9, "NATIONAL_CHARACTER_VARYING", "(?i)NATIONAL CHARACTER VARYING.*", OracleDataTypeCategory.ANSI, OracleDataTypeGroup.CHARACTER, OracleMasterDataType.NVARCHAR2, 32767L, 0L, 0L),
   NATIONAL_CHARACTER(10, "NATIONAL_CHARACTER", "(?i)NATIONAL CHARACTER.*", OracleDataTypeCategory.ANSI, OracleDataTypeGroup.CHARACTER, OracleMasterDataType.NCHAR, 32767L, 0L, 0L),
   NATIONAL_CHAR_VARYING(11, "NATIONAL_CHAR_VARYING", "(?i)NATIONAL CHAR VARYING.*", OracleDataTypeCategory.ANSI, OracleDataTypeGroup.CHARACTER, OracleMasterDataType.NVARCHAR2, 32767L, 0L, 0L),
   NATIONAL_CHAR(12, "NATIONAL_CHAR", "(?i)NATIONAL CHAR.*", OracleDataTypeCategory.ANSI, OracleDataTypeGroup.CHARACTER, OracleMasterDataType.NCHAR, 32767L, 0L, 0L),
   NCHAR_VARYING(13, "NCHAR_VARYING", "(?i)NCHAR VARYING.*", OracleDataTypeCategory.ANSI, OracleDataTypeGroup.CHARACTER, OracleMasterDataType.NVARCHAR2, 32767L, 0L, 0L),
   NCHAR(14, "NCHAR", "(?i)NCHAR.*", OracleDataTypeCategory.BUILT_IN, OracleDataTypeGroup.CHARACTER, OracleMasterDataType.NCHAR, 32767L, 0L, 0L),
   LONG_VARCHAR(15, "LONG_VARCHAR", "(?i)LONG VARCHAR.*", OracleDataTypeCategory.ANSI, OracleDataTypeGroup.BIG, null, 2147483647L, 0L, 0L),
   LONG_RAW(16, "LONG_RAW", "(?i)LONG RAW.*", OracleDataTypeCategory.BUILT_IN, OracleDataTypeGroup.BIG, null, 2147483647L, 0L, 0L),
   LONG(17, "LONG", "(?i)LONG.*", OracleDataTypeCategory.BUILT_IN, OracleDataTypeGroup.BIG, null, 2147483647L, 0L, 0L),
   TIMESTAMP_WITH_LOCAL_TIME_ZONE(18, "TIMESTAMP_WITH_LOCAL_TIME_ZONE", "(?i)TIMESTAMP.*WITH LOCAL TIME ZONE.*", OracleDataTypeCategory.BUILT_IN, OracleDataTypeGroup.CALENDAR, OracleMasterDataType.TIMESTAMP_WITH_LOCAL_TIME_ZONE, 11L, 0L, 9L),
   TIMESTAMP_WITH_TIME_ZONE(19, "TIMESTAMP_WITH_TIME_ZONE", "(?i)TIMESTAMP.*WITH TIME ZONE.*", OracleDataTypeCategory.BUILT_IN, OracleDataTypeGroup.CALENDAR, OracleMasterDataType.TIMESTAMP_WITH_TIME_ZONE, 13L, 0L, 9L),
   TIMESTAMP(20, "TIMESTAMP", "(?i)TIMESTAMP.*", OracleDataTypeCategory.BUILT_IN, OracleDataTypeGroup.CALENDAR, OracleMasterDataType.TIMESTAMP, 11L, 0L, 9L),
   VARCHAR2(21, "VARCHAR2", "(?i)VARCHAR2.*", OracleDataTypeCategory.BUILT_IN, OracleDataTypeGroup.CHARACTER, OracleMasterDataType.VARCHAR2, 32767L, 0L, 0L),
   VARCHAR(22, "VARCHAR", "(?i)VARCHAR.*", OracleDataTypeCategory.BUILT_IN, OracleDataTypeGroup.CHARACTER, OracleMasterDataType.VARCHAR2, 32767L, 0L, 0L),
   BFILE(23, "BFILE", "(?i)BFILE.*", OracleDataTypeCategory.BUILT_IN, OracleDataTypeGroup.LARGE, null, 530L, 0L, 0L),
   BINARY_DOUBLE(24, "BINARY_DOUBLE", "(?i)BINARY_DOUBLE.*", OracleDataTypeCategory.BUILT_IN, OracleDataTypeGroup.NUMERIC, OracleMasterDataType.BINARY_DOUBLE, 8L, 0L, 0L),
   BINARY_FLOAT(25, "BINARY_FLOAT", "(?i)BINARY_FLOAT.*", OracleDataTypeCategory.BUILT_IN, OracleDataTypeGroup.NUMERIC, OracleMasterDataType.BINARY_FLOAT, 4L, 0L, 0L),
   BLOB(26, "BLOB", "(?i)BLOB.*", OracleDataTypeCategory.BUILT_IN, OracleDataTypeGroup.LARGE, OracleMasterDataType.BLOB, 4294967295L, 0L, 0L),
   CLOB(27, "CLOB", "(?i)CLOB.*", OracleDataTypeCategory.BUILT_IN, OracleDataTypeGroup.LARGE, OracleMasterDataType.CLOB, 4294967295L, 0L, 0L),
   DATE(28, "DATE", "(?i)DATE.*", OracleDataTypeCategory.BUILT_IN, OracleDataTypeGroup.CALENDAR, OracleMasterDataType.DATE, 7L, 0L, 0L),
   DBURITYPE(29, "DBURITYPE", "(?i)DBURITYPE.*", OracleDataTypeCategory.XML, OracleDataTypeGroup.URI, null, 1L, 0L, 0L),
   DECIMAL(30, "DECIMAL", "(?i)DECIMAL.*", OracleDataTypeCategory.ANSI, OracleDataTypeGroup.NUMERIC, OracleMasterDataType.DECIMAL, 22L, 38L, 127L),
   DOUBLE_PRECISION(31, "DOUBLE_PRECISION", "(?i)DOUBLE PRECISION.*", OracleDataTypeCategory.ANSI, OracleDataTypeGroup.NUMERIC, OracleMasterDataType.DOUBLE, 22L, 126L, 127L),
   FLOAT(32, "FLOAT", "(?i)FLOAT.*", OracleDataTypeCategory.BUILT_IN, OracleDataTypeGroup.NUMERIC, OracleMasterDataType.FLOAT, 22L, 126L, 127L),
   HTTPURITYPE(33, "HTTPURITYPE", "(?i)HTTPURITYPE.*", OracleDataTypeCategory.XML, OracleDataTypeGroup.URI, null, 1L, 0L, 0L),
   JSON(34, "JSON", "(?i)JSON.*", OracleDataTypeCategory.BUILT_IN, OracleDataTypeGroup.JSON, null, 8200L, 0L, 0L),
   NCLOB(35, "NCLOB", "(?i)NCLOB.*", OracleDataTypeCategory.BUILT_IN, OracleDataTypeGroup.LARGE, null, 4294967295L, 0L, 0L),
   NUMBER(36, "NUMBER", "(?i)NUMBER.*", OracleDataTypeCategory.BUILT_IN, OracleDataTypeGroup.NUMERIC, OracleMasterDataType.NUMBER, 22L, 38L, 127L),
   NUMERIC(37, "NUMERIC", "(?i)NUMERIC.*", OracleDataTypeCategory.ANSI, OracleDataTypeGroup.NUMERIC, OracleMasterDataType.NUMBER, 22L, 38L, 127L),
   NVARCHAR2(38, "NVARCHAR2", "(?i)NVARCHAR2.*", OracleDataTypeCategory.BUILT_IN, OracleDataTypeGroup.CHARACTER, OracleMasterDataType.NVARCHAR2, 32767L, 0L, 0L),
   RAW(39, "RAW", "(?i)RAW.*", OracleDataTypeCategory.BUILT_IN, OracleDataTypeGroup.BIG, null, 32767L, 0L, 0L),
   REAL(40, "REAL", "(?i)REAL.*", OracleDataTypeCategory.ANSI, OracleDataTypeGroup.NUMERIC, OracleMasterDataType.NUMBER, 22L, 63L, 127L),
   ROWID(41, "ROWID", "(?i)ROWID.*", OracleDataTypeCategory.ROWID, OracleDataTypeGroup.XML, null, 10L, 0L, 0L),
   SDO_GEOMETRY(42, "SDO_GEOMETRY", "(?i)SDO_GEOMETRY.*", OracleDataTypeCategory.SPATIAL, OracleDataTypeGroup.SPATIAL, null, 1L, 0L, 0L),
   SDO_GEORASTER(43, "SDO_GEORASTER", "(?i)SDO_GEORASTER.*", OracleDataTypeCategory.SPATIAL, OracleDataTypeGroup.SPATIAL, null, 1L, 0L, 0L),
   SDO_TOPO_GEOMETRY(44, "SDO_TOPO_GEOMETRY", "(?i)SDO_TOPO_GEOMETRY.*", OracleDataTypeCategory.SPATIAL, OracleDataTypeGroup.SPATIAL, null, 1L, 0L, 0L),
   SMALLINT(45, "SMALLINT", "(?i)SMALLINT.*", OracleDataTypeCategory.ANSI, OracleDataTypeGroup.NUMERIC, OracleMasterDataType.NUMBER, 22L, 38L, 0L),
   UROWID(46, "UROWID", "(?i)UROWID.*", OracleDataTypeCategory.ROWID, OracleDataTypeGroup.XML, null, 4000L, 0L, 0L),
   XDBURITYPE(47, "XDBURITYPE", "(?i)XDBURITYPE.*", OracleDataTypeCategory.XML, OracleDataTypeGroup.URI, null, 1L, 0L, 0L),
   XMLTYPE(48, "XMLTYPE", "(?i)XMLTYPE.*", OracleDataTypeCategory.XML, OracleDataTypeGroup.XML, null, 2000L, 0L, 0L);

   public final int priority;
   public final String name;
   public final String template;
   public final OracleDataTypeCategory category;
   public final OracleDataTypeGroup group;
   public final OracleMasterDataType master;
   public final long length;
   public final long precision;
   public final long scale;
   private final Pattern pattern;

   private OracleDataType(int priority, String name, String template, OracleDataTypeCategory category, OracleDataTypeGroup group, OracleMasterDataType master, long length, long precision, long scale) {
      this.priority = priority;
      this.name = name;
      this.template = template;
      this.category = category;
      this.group = group;
      this.master = master;
      this.length = length;
      this.precision = precision;
      this.scale = scale;
      this.pattern = Pattern.compile(template);
   }

   private boolean accepts(String type) {
      return this.pattern.matcher(type).matches();
   }

   public static Optional type(String columnType) {
      Optional optional = Optional.empty();
      OracleDataType[] var2 = values();
      int var3 = var2.length;

      for(int var4 = 0; var4 < var3; ++var4) {
         OracleDataType oracleType = var2[var4];
         if (oracleType.accepts(columnType)) {
            optional = Optional.of(oracleType);
            break;
         }
      }

      return optional;
   }

   // $FF: synthetic method
   private static OracleDataType[] $values() {
      return new OracleDataType[]{CHARACTER_VARYING, CHARACTER, CHAR_VARYING, CHAR, INTERVAL_DAY_TO_SECOND, INTERVAL_YEAR_TO_MONTH, INTEGER, INT, NATIONAL_CHARACTER_VARYING, NATIONAL_CHARACTER, NATIONAL_CHAR_VARYING, NATIONAL_CHAR, NCHAR_VARYING, NCHAR, LONG_VARCHAR, LONG_RAW, LONG, TIMESTAMP_WITH_LOCAL_TIME_ZONE, TIMESTAMP_WITH_TIME_ZONE, TIMESTAMP, VARCHAR2, VARCHAR, BFILE, BINARY_DOUBLE, BINARY_FLOAT, BLOB, CLOB, DATE, DBURITYPE, DECIMAL, DOUBLE_PRECISION, FLOAT, HTTPURITYPE, JSON, NCLOB, NUMBER, NUMERIC, NVARCHAR2, RAW, REAL, ROWID, SDO_GEOMETRY, SDO_GEORASTER, SDO_TOPO_GEOMETRY, SMALLINT, UROWID, XDBURITYPE, XMLTYPE};
   }
}
