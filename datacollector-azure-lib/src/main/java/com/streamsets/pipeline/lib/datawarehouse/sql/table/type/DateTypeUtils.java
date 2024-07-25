package com.streamsets.pipeline.lib.datawarehouse.sql.table.type;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;

public class DateTypeUtils {
   public static boolean isDateType(ColumnType columnType) {
      return ColumnType.DATE.equals(columnType) || ColumnType.TIME.equals(columnType) || ColumnType.DATETIME.equals(columnType) || ColumnType.DATETIME2.equals(columnType) || ColumnType.SMALLDATETIME.equals(columnType);
   }

   public static boolean isDateType(Field.Type fieldType) {
      return Type.DATE.equals(fieldType) || Type.TIME.equals(fieldType) || Type.DATETIME.equals(fieldType) || Type.ZONED_DATETIME.equals(fieldType);
   }

   public static FieldToStringFieldConverter getDateConverter(Field.Type fieldType, ColumnType columnType) {
      FieldToStringFieldConverter converter = null;
      if (!Type.ZONED_DATETIME.equals(fieldType)) {
         if (ColumnType.TIME.equals(columnType) && !Type.DATE.equals(fieldType)) {
            converter = FieldToStringFieldConverter.TIME_CONVERTER;
         } else if (ColumnType.DATE.equals(columnType) && !Type.TIME.equals(fieldType)) {
            converter = FieldToStringFieldConverter.DATE_CONVERTER;
         } else if (ColumnType.DATETIME2.equals(columnType) || ColumnType.SMALLDATETIME.equals(columnType)) {
            converter = FieldToStringFieldConverter.DATETIME_CONVERTER;
         }
      }

      return converter;
   }
}
