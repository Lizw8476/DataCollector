package com.streamsets.pipeline.stage.bigquery.enterprise.destination.utils;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.BigQueryDataConfigs;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions.BigQueryColumnType;
import com.streamsets.stage.config.data.TypeHandler;
import com.streamsets.stage.config.definitions.ColumnDef;
import com.streamsets.stage.config.definitions.ColumnType;
import com.streamsets.stage.config.definitions.StringFieldConverter;

public class BigQueryTypeHandler implements TypeHandler {
   private static BigQueryTypeHandler instance;

   private BigQueryTypeHandler() {
   }

   public static BigQueryTypeHandler getInstance() {
      if (instance == null) {
         instance = new BigQueryTypeHandler();
      }

      return instance;
   }

   public BigQueryColumnType getInferredDbType(Field.Type fieldType) {
      switch (fieldType) {
         case CHAR:
         case STRING:
            return BigQueryColumnType.STRING;
         case LONG:
            return BigQueryColumnType.BIGNUMERIC;
         case INTEGER:
         case SHORT:
            return BigQueryColumnType.INT64;
         case BYTE:
         case BYTE_ARRAY:
            return BigQueryColumnType.BYTES;
         case DECIMAL:
            return BigQueryColumnType.NUMERIC;
         case DOUBLE:
         case FLOAT:
            return BigQueryColumnType.FLOAT;
         case BOOLEAN:
            return BigQueryColumnType.BOOL;
         case TIME:
            return BigQueryColumnType.TIME;
         case DATE:
            return BigQueryColumnType.DATE;
         case DATETIME:
         case ZONED_DATETIME:
            return BigQueryColumnType.DATETIME;
         case LIST:
         case MAP:
         case LIST_MAP:
            return BigQueryColumnType.STRUCT;
         case FILE_REF:
         default:
            return null;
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
         case SHORT:
         case BYTE:
         case DECIMAL:
         case DOUBLE:
         case FLOAT:
         case BOOLEAN:
            return StringFieldConverter.OBJECT_CONVERTER;
         case BYTE_ARRAY:
            return StringFieldConverter.BYTE_ARRAY_CONVERTER;
         case TIME:
            return StringFieldConverter.TIME_CONVERTER;
         case DATE:
            return StringFieldConverter.DATE_CONVERTER;
         case DATETIME:
            return StringFieldConverter.DATETIME_CONVERTER;
         case ZONED_DATETIME:
            return StringFieldConverter.ZONED_DATETIME_CONVERTER;
         case LIST:
         case MAP:
         case LIST_MAP:
            return StringFieldConverter.JSON_CONVERTER;
         case FILE_REF:
         default:
            return null;
      }
   }

   public StringFieldConverter getConverterFor(Field.Type fieldType, ColumnType targetColumnType) {
      BigQueryColumnType inferredColumnType = this.getInferredDbType(fieldType);
      if (inferredColumnType == null) {
         return null;
      } else if (BigQueryColumnType.matches(inferredColumnType, targetColumnType)) {
         return this.getTypeConverter(fieldType);
      } else {
         switch ((BigQueryColumnType)targetColumnType) {
            case STRING:
               return this.getTypeConverter(fieldType);
            case INTEGER:
            case INT64:
            case FLOAT:
            case FLOAT64:
            case NUMERIC:
            case BIGNUMERIC:
               switch (fieldType) {
                  case STRING:
                  case LONG:
                  case INTEGER:
                  case SHORT:
                  case BYTE:
                  case DECIMAL:
                  case DOUBLE:
                  case FLOAT:
                     return StringFieldConverter.OBJECT_CONVERTER;
                  case BYTE_ARRAY:
                  default:
                     return null;
               }
            case RECORD:
            case STRUCT:
               return StringFieldConverter.JSON_CONVERTER;
            case DATE:
               return StringFieldConverter.DATE_CONVERTER;
            case TIME:
               return StringFieldConverter.TIME_CONVERTER;
            case DATETIME:
            case TIMESTAMP:
               return StringFieldConverter.DATETIME_CONVERTER;
            default:
               return null;
         }
      }
   }

   public String getDefaultValue(BigQueryDataConfigs configs, BigQueryColumnType columnType) {
      switch (columnType) {
         case STRING:
            return configs.stringTypeDefault;
         case INTEGER:
         case INT64:
            return configs.numberDefault;
         case FLOAT:
         case FLOAT64:
            return configs.floatDefault;
         case NUMERIC:
         case BIGNUMERIC:
            return configs.decimalDefault;
         case RECORD:
         case STRUCT:
         case GEOGRAPHY:
         default:
            return null;
         case DATE:
            return configs.dateDefault;
         case TIME:
            return configs.timeDefault;
         case DATETIME:
            return configs.dateTimeDefault;
         case TIMESTAMP:
            return configs.timestampTzDefault;
         case BOOLEAN:
         case BOOL:
            return configs.booleanDefault;
         case BYTES:
            return configs.bytesDefault;
      }
   }
}
