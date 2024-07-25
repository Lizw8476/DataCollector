package com.streamsets.pipeline.stage.destination.snowflake.utils;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.stage.destination.snowflake.definitions.SnowflakeColumnType;
import com.streamsets.stage.config.data.TypeHandler;
import com.streamsets.stage.config.definitions.ColumnDef;
import com.streamsets.stage.config.definitions.ColumnType;
import com.streamsets.stage.config.definitions.StringFieldConverter;
import org.apache.commons.lang3.StringUtils;

public class SnowflakeTypeHandler implements TypeHandler {
   private static SnowflakeTypeHandler instance;

   private SnowflakeTypeHandler() {
   }

   public static SnowflakeTypeHandler getInstance() {
      if (instance == null) {
         instance = new SnowflakeTypeHandler();
      }

      return instance;
   }

   private static TYPES of(Field.Type fieldType) {
      return SnowflakeTypeHandler.TYPES.valueOf(fieldType.name());
   }

   private static TYPES of(SnowflakeColumnType columnType) {
      TYPES[] var1 = SnowflakeTypeHandler.TYPES.values();
      int var2 = var1.length;

      for(int var3 = 0; var3 < var2; ++var3) {
         TYPES type = var1[var3];
         if (type.getColumnType() == columnType) {
            return type;
         }
      }

      return SnowflakeTypeHandler.TYPES.STRING;
   }

   public SnowflakeColumnType getInferredDbType(Field.Type fieldType) {
      return of(fieldType).getColumnType();
   }

   public Field.Type getInferredFieldType(ColumnDef columnDef) {
      Field.Type fieldType = null;
      if (columnDef.getType() == SnowflakeColumnType.NUMBER) {
         String typeAsString = columnDef.getTypeAsString();
         String scaleAndPrecision = StringUtils.substringBetween(typeAsString, "(", ")");
         if (scaleAndPrecision != null) {
            String precision = scaleAndPrecision.split(",")[1];
            if (Integer.parseInt(precision) > 0) {
               fieldType = Type.DOUBLE;
            }
         }
      }

      if (fieldType == null) {
         fieldType = of((SnowflakeColumnType)columnDef.getType()).getFieldType();
      }

      return fieldType;
   }

   private StringFieldConverter getTypeConverter(Field.Type fieldType) {
      return of(fieldType).getConverter();
   }

   public StringFieldConverter getConverterFor(Field.Type fieldType, ColumnType targetColumnType) {
      ColumnType inferredColumnType = this.getInferredDbType(fieldType);
      if (inferredColumnType == null) {
         return null;
      } else if (inferredColumnType == targetColumnType) {
         return this.getTypeConverter(fieldType);
      } else {
         switch ((SnowflakeColumnType)targetColumnType) {
            case CHAR:
            case VARCHAR:
            case GEOGRAPHY:
               return this.getTypeConverter(fieldType);
            case FLOAT:
            case NUMBER:
               switch (fieldType) {
                  case FLOAT:
                  case DOUBLE:
                  case DECIMAL:
                     return StringFieldConverter.OBJECT_CONVERTER;
                  default:
                     return null;
               }
            case DOUBLE:
               switch (fieldType) {
                  case BYTE:
                  case SHORT:
                  case INTEGER:
                  case LONG:
                     return StringFieldConverter.OBJECT_CONVERTER;
                  default:
                     return null;
               }
            default:
               return null;
         }
      }
   }

   private static enum TYPES {
      STRING(Type.STRING, SnowflakeColumnType.VARCHAR, StringFieldConverter.OBJECT_CONVERTER),
      CHAR(Type.STRING, SnowflakeColumnType.CHAR, StringFieldConverter.OBJECT_CONVERTER),
      LONG(Type.LONG, SnowflakeColumnType.NUMBER, StringFieldConverter.OBJECT_CONVERTER),
      INTEGER(Type.INTEGER, SnowflakeColumnType.NUMBER, StringFieldConverter.OBJECT_CONVERTER),
      BYTE(Type.BYTE, SnowflakeColumnType.NUMBER, StringFieldConverter.OBJECT_CONVERTER),
      SHORT(Type.SHORT, SnowflakeColumnType.NUMBER, StringFieldConverter.OBJECT_CONVERTER),
      DOUBLE(Type.DOUBLE, SnowflakeColumnType.DOUBLE, StringFieldConverter.OBJECT_CONVERTER),
      FLOAT(Type.DOUBLE, SnowflakeColumnType.FLOAT, StringFieldConverter.OBJECT_CONVERTER),
      DECIMAL(Type.DOUBLE, SnowflakeColumnType.FLOAT, StringFieldConverter.OBJECT_CONVERTER),
      DECIMAL_COLUMN(Type.DOUBLE, SnowflakeColumnType.DECIMAL, StringFieldConverter.OBJECT_CONVERTER),
      BOOLEAN(Type.BOOLEAN, SnowflakeColumnType.BOOLEAN, StringFieldConverter.OBJECT_CONVERTER),
      DATETIME(Type.DATETIME, SnowflakeColumnType.TIMESTAMP_NTZ, StringFieldConverter.DATETIME_CONVERTER),
      LIST_MAP(Type.LIST_MAP, SnowflakeColumnType.VARIANT, StringFieldConverter.JSON_CONVERTER),
      MAP(Type.MAP, SnowflakeColumnType.VARIANT, StringFieldConverter.JSON_CONVERTER),
      DATE(Type.DATE, SnowflakeColumnType.DATE, StringFieldConverter.DATE_CONVERTER),
      TIME(Type.TIME, SnowflakeColumnType.TIME, StringFieldConverter.TIME_CONVERTER),
      ZONED_DATETIME(Type.ZONED_DATETIME, SnowflakeColumnType.TIMESTAMP_TZ, StringFieldConverter.ZONED_DATETIME_CONVERTER),
      BYTE_ARRAY(Type.BYTE_ARRAY, SnowflakeColumnType.BINARY, StringFieldConverter.HEX_CONVERTER),
      LIST(Type.LIST, SnowflakeColumnType.ARRAY, StringFieldConverter.JSON_CONVERTER),
      GEOGRAPHY(Type.STRING, SnowflakeColumnType.GEOGRAPHY, StringFieldConverter.OBJECT_CONVERTER),
      BLOB(Type.BYTE_ARRAY, SnowflakeColumnType.BINARY, StringFieldConverter.HEX_CONVERTER),
      CLOB(Type.STRING, SnowflakeColumnType.VARCHAR, StringFieldConverter.OBJECT_CONVERTER),
      FILE_REF(Type.FILE_REF, null, null);

      private final Field.Type fieldType;
      private final SnowflakeColumnType columnType;
      private final StringFieldConverter converter;

      private TYPES(Field.Type fieldType, SnowflakeColumnType columnType, StringFieldConverter converter) {
         this.fieldType = fieldType;
         this.columnType = columnType;
         this.converter = converter;
      }

      Field.Type getFieldType() {
         return this.fieldType;
      }

      SnowflakeColumnType getColumnType() {
         return this.columnType;
      }

      StringFieldConverter getConverter() {
         return this.converter;
      }

      // $FF: synthetic method
      private static TYPES[] $values() {
         return new TYPES[]{STRING, CHAR, LONG, INTEGER, BYTE, SHORT, DOUBLE, FLOAT, DECIMAL, DECIMAL_COLUMN, BOOLEAN, DATETIME, LIST_MAP, MAP, DATE, TIME, ZONED_DATETIME, BYTE_ARRAY, LIST, GEOGRAPHY, BLOB, CLOB, FILE_REF};
      }
   }
}
