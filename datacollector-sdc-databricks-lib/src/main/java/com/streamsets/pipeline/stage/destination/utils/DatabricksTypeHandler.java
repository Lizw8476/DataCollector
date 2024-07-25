package com.streamsets.pipeline.stage.destination.utils;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.stage.destination.definitions.DatabricksColumnType;
import com.streamsets.stage.config.data.TypeHandler;
import com.streamsets.stage.config.definitions.ColumnDef;
import com.streamsets.stage.config.definitions.ColumnType;
import com.streamsets.stage.config.definitions.StringFieldConverter;

public class DatabricksTypeHandler implements TypeHandler {
   private static DatabricksTypeHandler instance;

   private DatabricksTypeHandler() {
   }

   public static DatabricksTypeHandler getInstance() {
      if (instance == null) {
         instance = new DatabricksTypeHandler();
      }

      return instance;
   }

   public DatabricksColumnType getInferredDbType(Field.Type fieldType) {
      switch (fieldType) {
         case CHAR:
         case STRING:
            return DatabricksColumnType.STRING;
         case LONG:
            return DatabricksColumnType.BIGINT;
         case INTEGER:
            return DatabricksColumnType.INT;
         case BYTE:
            return DatabricksColumnType.TINYINT;
         case SHORT:
            return DatabricksColumnType.SMALLINT;
         case DECIMAL:
            return DatabricksColumnType.DECIMAL;
         case FLOAT:
            return DatabricksColumnType.FLOAT;
         case DOUBLE:
            return DatabricksColumnType.DOUBLE;
         case BOOLEAN:
            return DatabricksColumnType.BOOLEAN;
         case TIME:
         case DATETIME:
            return DatabricksColumnType.TIMESTAMP;
         case DATE:
         case ZONED_DATETIME:
            return DatabricksColumnType.DATE;
         case BYTE_ARRAY:
            return DatabricksColumnType.BINARY;
         case FILE_REF:
            return null;
         case MAP:
         case LIST_MAP:
         case LIST:
         default:
            throw new IllegalArgumentException(String.format("Unexpected Field.Type '%s'", fieldType));
      }
   }

   public Field.Type getInferredFieldType(ColumnDef columnDef) {
      return Type.STRING;
   }

   private StringFieldConverter getTypeConverter(Field.Type fieldType) {
      switch (fieldType) {
         case CHAR:
         case STRING:
         case LONG:
         case INTEGER:
         case BYTE:
         case SHORT:
         case DECIMAL:
         case FLOAT:
         case DOUBLE:
         case BOOLEAN:
            return StringFieldConverter.OBJECT_CONVERTER;
         case TIME:
            return StringFieldConverter.TIME_CONVERTER;
         case DATETIME:
            return StringFieldConverter.DATETIME_CONVERTER;
         case DATE:
            return StringFieldConverter.DATE_CONVERTER;
         case ZONED_DATETIME:
            return StringFieldConverter.ZONED_DATETIME_CONVERTER;
         case BYTE_ARRAY:
            return StringFieldConverter.HEX_CONVERTER;
         case FILE_REF:
         case LIST:
            return null;
         case MAP:
         case LIST_MAP:
            return StringFieldConverter.JSON_CONVERTER;
         default:
            throw new IllegalArgumentException(String.format("Unexpected Field.Type '%s'", fieldType));
      }
   }

   public StringFieldConverter getConverterFor(Field.Type fieldType, ColumnType targetColumnType) {
      DatabricksColumnType inferredColumnType = this.getInferredDbType(fieldType);
      if (inferredColumnType == null) {
         return null;
      } else if (inferredColumnType == targetColumnType) {
         return this.getTypeConverter(fieldType);
      } else {
         switch ((DatabricksColumnType)targetColumnType) {
            case STRING:
               return this.getTypeConverter(fieldType);
            case TINYINT:
            case SMALLINT:
            case INT:
            case BIGINT:
            case FLOAT:
            case DOUBLE:
            case DECIMAL:
               switch (fieldType) {
                  case LONG:
                  case INTEGER:
                  case BYTE:
                  case SHORT:
                  case DECIMAL:
                  case FLOAT:
                  case DOUBLE:
                     return StringFieldConverter.OBJECT_CONVERTER;
                  default:
                     return null;
               }
            default:
               return null;
         }
      }
   }
}
