package com.streamsets.pipeline.lib.datawarehouse.sql.table.type;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;

public class TypeUtils {
   public static ColumnType getInferredDbType(Field.Type fieldType) {
      switch (fieldType) {
         case BOOLEAN:
            return ColumnType.BIT;
         case BYTE_ARRAY:
            return ColumnType.BINARY;
         case CHAR:
            return ColumnType.VARCHAR;
         case DATE:
            return ColumnType.DATE;
         case DATETIME:
            return ColumnType.DATETIME;
         case DECIMAL:
            return ColumnType.NUMERIC;
         case DOUBLE:
            return ColumnType.FLOAT;
         case FLOAT:
            return ColumnType.REAL;
         case INTEGER:
            return ColumnType.INT;
         case LONG:
            return ColumnType.BIGINT;
         case BYTE:
         case SHORT:
            return ColumnType.SMALLINT;
         case STRING:
            return ColumnType.VARCHAR;
         case TIME:
            return ColumnType.TIME;
         case ZONED_DATETIME:
            return ColumnType.VARCHAR;
         case MAP:
         case LIST_MAP:
         case LIST:
         case FILE_REF:
            return null;
         default:
            throw new IllegalArgumentException(String.format("Unexpected Field.Type '%s'", fieldType));
      }
   }

   static FieldToStringFieldConverter getTypeConverter(Field.Type fieldType) {
      switch (fieldType) {
         case BOOLEAN:
            return FieldToStringFieldConverter.BOOLEAN_CONVERTER;
         case BYTE_ARRAY:
            return FieldToStringFieldConverter.HEX_CONVERTER;
         case CHAR:
         case DECIMAL:
         case DOUBLE:
         case FLOAT:
         case INTEGER:
         case LONG:
         case BYTE:
         case SHORT:
         case STRING:
            return FieldToStringFieldConverter.OBJECT_CONVERTER;
         case DATE:
            return FieldToStringFieldConverter.DATE_CONVERTER;
         case DATETIME:
            return FieldToStringFieldConverter.DATETIME_CONVERTER;
         case TIME:
            return FieldToStringFieldConverter.TIME_CONVERTER;
         case ZONED_DATETIME:
            return FieldToStringFieldConverter.ZONED_DATETIME_CONVERTER;
         case MAP:
         case LIST_MAP:
            return FieldToStringFieldConverter.TO_JSON_CONVERTER;
         case LIST:
         case FILE_REF:
            return null;
         default:
            throw new IllegalArgumentException(String.format("Unexpected Field.Type '%s'", fieldType));
      }
   }

   public static FieldToStringFieldConverter getNewLineReplacerConverter(String newLineReplacement) {
      return (c, f) -> {
         return Field.create(f.getValueAsString().replace("\r\n", newLineReplacement).replace("\r", newLineReplacement).replace("\n", newLineReplacement));
      };
   }

   public static FieldToStringFieldConverter getConverterFor(Field.Type fieldType, ColumnType targetColumnType) {
      ColumnType inferredColumnType = getInferredDbType(fieldType);
      if (inferredColumnType != null) {
         if (inferredColumnType == targetColumnType) {
            return getTypeConverter(fieldType);
         }

         if (ColumnType.CHAR.equals(targetColumnType) || ColumnType.NCHAR.equals(targetColumnType) || ColumnType.VARCHAR.equals(targetColumnType) || ColumnType.NVARCHAR.equals(targetColumnType)) {
            return getTypeConverter(fieldType);
         }

         if (inferredColumnType.equals(ColumnType.BINARY) && ColumnType.VARBINARY.equals(targetColumnType)) {
            return FieldToStringFieldConverter.HEX_CONVERTER;
         }

         if (NumericTypeUtils.isConvertibleNumericType(targetColumnType)) {
            if (NumericTypeUtils.isConvertibleNumericType(fieldType) && NumericTypeUtils.canBeConverted(fieldType, targetColumnType)) {
               return FieldToStringFieldConverter.OBJECT_CONVERTER;
            }

            if (Type.BOOLEAN.equals(fieldType)) {
               return FieldToStringFieldConverter.BOOLEAN_CONVERTER;
            }
         } else if (DateTypeUtils.isDateType(fieldType) && DateTypeUtils.isDateType(targetColumnType)) {
            return DateTypeUtils.getDateConverter(fieldType, targetColumnType);
         }
      }

      return null;
   }
}
