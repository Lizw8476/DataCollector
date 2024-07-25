package com.streamsets.pipeline.stage.destination.utils;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.stage.destination.definitions.OracleBrandedColumnType;

public class TypeUtils {
   private static final int MAX_STRING_CHAR_SIZE = 4000;
   private static final int MAX_STRING_BYTE_SIZE = 2000;

   private TypeUtils() {
   }

   public static TYPES of(OracleBrandedColumnType oracleBrandedColumnType) {
      return TypeUtils.TYPES.valueOf(oracleBrandedColumnType.name());
   }

   public static TYPES of(Field.Type fieldType) {
      TYPES[] var1 = TypeUtils.TYPES.values();
      int var2 = var1.length;

      for(int var3 = 0; var3 < var2; ++var3) {
         TYPES type = var1[var3];
         if (type.getFieldType() == fieldType) {
            return type;
         }
      }

      return TypeUtils.TYPES.VARCHAR2;
   }

   public static OracleBrandedColumnType getInferredDbType(Field.Type fieldType) {
      return of(fieldType).getColumnType();
   }

   public static String getFieldSize(Field.Type fieldType, boolean createAsVarchar) {
      StringBuilder stringBuilder = new StringBuilder();
      if (createAsVarchar) {
         stringBuilder.append("(").append(4000).append(")");
         return stringBuilder.toString();
      } else if (of(fieldType).getSize() != -1) {
         stringBuilder.append("(").append(of(fieldType).getSize()).append(")");
         return stringBuilder.toString();
      } else {
         return "";
      }
   }

   private static enum TYPES {
      VARCHAR2(OracleBrandedColumnType.VARCHAR2, Type.STRING, 4000),
      NVARCHAR2(OracleBrandedColumnType.NVARCHAR2, Type.STRING, 4000),
      NUMBER(OracleBrandedColumnType.NUMBER, Type.DECIMAL, -1),
      FLOAT(OracleBrandedColumnType.FLOAT, Type.FLOAT, -1),
      LONG(OracleBrandedColumnType.LONG, Type.LONG, -1),
      DATE(OracleBrandedColumnType.DATE, Type.DATE, -1),
      BINARY_FLOAT(OracleBrandedColumnType.BINARY_FLOAT, Type.BYTE_ARRAY, -1),
      BINARY_DOUBLE(OracleBrandedColumnType.BINARY_DOUBLE, Type.BYTE_ARRAY, -1),
      TIMESTAMP(OracleBrandedColumnType.TIMESTAMP, Type.DATETIME, -1),
      TIMESTAMP_WITH_TIME_ZONE(OracleBrandedColumnType.TIMESTAMP_WITH_TIME_ZONE, Type.ZONED_DATETIME, -1),
      TIMESTAMP_WITH_LOCAL_TIME_ZONE(OracleBrandedColumnType.TIMESTAMP_WITH_LOCAL_TIME_ZONE, Type.ZONED_DATETIME, -1),
      INTERVAL_YEAR_TO_MONTH(OracleBrandedColumnType.INTERVAL_YEAR_TO_MONTH, Type.LONG, -1),
      INTERVAL_DAY_TO_SECOND(OracleBrandedColumnType.INTERVAL_DAY_TO_SECOND, Type.LONG, -1),
      RAW(OracleBrandedColumnType.RAW, Type.BYTE_ARRAY, 2000),
      LONG_RAW(OracleBrandedColumnType.LONG_RAW, Type.BYTE_ARRAY, -1),
      ROWID(OracleBrandedColumnType.ROWID, Type.STRING, -1),
      UROWID(OracleBrandedColumnType.UROWID, Type.STRING, -1),
      CHAR(OracleBrandedColumnType.CHAR, Type.CHAR, -1),
      NCHAR(OracleBrandedColumnType.NCHAR, Type.CHAR, -1),
      CLOB(OracleBrandedColumnType.CLOB, Type.STRING, -1),
      NCLOB(OracleBrandedColumnType.NCLOB, Type.STRING, -1),
      BLOB(OracleBrandedColumnType.BLOB, Type.BYTE_ARRAY, -1),
      BFILE(OracleBrandedColumnType.BFILE, Type.BYTE_ARRAY, -1),
      CHARACTER(OracleBrandedColumnType.CHAR, Type.CHAR, -1),
      CHARACTER_VARYING(OracleBrandedColumnType.VARCHAR2, Type.STRING, 4000),
      CHAR_VARYING(OracleBrandedColumnType.VARCHAR2, Type.STRING, 4000),
      NATIONAL_CHARACTER(OracleBrandedColumnType.NCHAR, Type.CHAR, -1),
      NATIONAL_CHAR(OracleBrandedColumnType.NCHAR, Type.CHAR, -1),
      NATIONAL_CHARACTER_VARYING(OracleBrandedColumnType.NVARCHAR2, Type.STRING, 4000),
      NATIONAL_CHAR_VARYING(OracleBrandedColumnType.NVARCHAR2, Type.STRING, 4000),
      NCHAR_VARYING(OracleBrandedColumnType.NVARCHAR2, Type.STRING, 4000),
      NUMERIC(OracleBrandedColumnType.NUMBER, Type.DECIMAL, -1),
      DECIMAL(OracleBrandedColumnType.NUMBER, Type.DECIMAL, -1),
      INTEGER(OracleBrandedColumnType.NUMBER, Type.INTEGER, -1),
      INT(OracleBrandedColumnType.NUMBER, Type.INTEGER, -1),
      SMALLINT(OracleBrandedColumnType.NUMBER, Type.SHORT, -1),
      DOUBLE_PRECISION(OracleBrandedColumnType.FLOAT, Type.DOUBLE, -1),
      REAL(OracleBrandedColumnType.FLOAT, Type.FLOAT, -1),
      VARCHAR(OracleBrandedColumnType.VARCHAR, Type.STRING, 4000),
      LONG_VARCHAR(OracleBrandedColumnType.LONG, Type.STRING, -1),
      DBURITYPE(OracleBrandedColumnType.XMLTYPE, Type.STRING, -1),
      HTTPURITYPE(OracleBrandedColumnType.XMLTYPE, Type.STRING, -1),
      XDBURITYPE(OracleBrandedColumnType.XMLTYPE, Type.STRING, -1),
      XMLTYPE(OracleBrandedColumnType.XMLTYPE, Type.STRING, -1),
      SDO_GEOMETRY(OracleBrandedColumnType.GEOMETRY, Type.LIST_MAP, -1),
      SDO_GEORASTER(OracleBrandedColumnType.GEOMETRY, Type.LIST_MAP, -1),
      SDO_TOPO_GEOMETRY(OracleBrandedColumnType.GEOMETRY, Type.LIST_MAP, -1);

      private final OracleBrandedColumnType columnType;
      private final Field.Type fieldType;
      private final int size;

      private TYPES(OracleBrandedColumnType columnType, Field.Type fieldType, int size) {
         this.columnType = columnType;
         this.fieldType = fieldType;
         this.size = size;
      }

      public OracleBrandedColumnType getColumnType() {
         return this.columnType;
      }

      public Field.Type getFieldType() {
         return this.fieldType;
      }

      public int getSize() {
         return this.size;
      }

      // $FF: synthetic method
      private static TYPES[] $values() {
         return new TYPES[]{VARCHAR2, NVARCHAR2, NUMBER, FLOAT, LONG, DATE, BINARY_FLOAT, BINARY_DOUBLE, TIMESTAMP, TIMESTAMP_WITH_TIME_ZONE, TIMESTAMP_WITH_LOCAL_TIME_ZONE, INTERVAL_YEAR_TO_MONTH, INTERVAL_DAY_TO_SECOND, RAW, LONG_RAW, ROWID, UROWID, CHAR, NCHAR, CLOB, NCLOB, BLOB, BFILE, CHARACTER, CHARACTER_VARYING, CHAR_VARYING, NATIONAL_CHARACTER, NATIONAL_CHAR, NATIONAL_CHARACTER_VARYING, NATIONAL_CHAR_VARYING, NCHAR_VARYING, NUMERIC, DECIMAL, INTEGER, INT, SMALLINT, DOUBLE_PRECISION, REAL, VARCHAR, LONG_VARCHAR, DBURITYPE, HTTPURITYPE, XDBURITYPE, XMLTYPE, SDO_GEOMETRY, SDO_GEORASTER, SDO_TOPO_GEOMETRY};
      }
   }
}
