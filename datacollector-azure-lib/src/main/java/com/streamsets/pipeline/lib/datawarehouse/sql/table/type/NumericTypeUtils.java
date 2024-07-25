package com.streamsets.pipeline.lib.datawarehouse.sql.table.type;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import java.util.HashMap;

public enum NumericTypeUtils {
   BYTE(8, false),
   SHORT(16, false),
   INTEGER(32, false),
   LONG(64, false),
   FLOAT(32, true),
   DOUBLE(64, true),
   DECIMAL(128, true);

   private final int size;
   private final boolean floatingPoint;
   private static final HashMap fieldNumericType = new HashMap();
   private static final HashMap sqlNumericType;

   private NumericTypeUtils(int size, boolean floatingPoint) {
      this.size = size;
      this.floatingPoint = floatingPoint;
   }

   public int getSize() {
      return this.size;
   }

   private boolean smallerThan(NumericTypeUtils numericType) {
      return this.size < numericType.getSize();
   }

   private boolean isCompatibleFloating(NumericTypeUtils targetType) {
      return !this.floatingPoint || targetType.floatingPoint;
   }

   private boolean canBeConverted(NumericTypeUtils targetType) {
      return this == targetType || DECIMAL.equals(targetType) || this.isCompatibleFloating(targetType) && !targetType.smallerThan(this);
   }

   public static boolean canBeConverted(Field.Type fieldType, ColumnType columnType) {
      return ((NumericTypeUtils)fieldNumericType.get(fieldType)).canBeConverted((NumericTypeUtils)sqlNumericType.get(columnType));
   }

   public static boolean isConvertibleNumericType(Field.Type type) {
      return fieldNumericType.containsKey(type);
   }

   public static boolean isConvertibleNumericType(ColumnType type) {
      return sqlNumericType.containsKey(type);
   }

   // $FF: synthetic method
   private static NumericTypeUtils[] $values() {
      return new NumericTypeUtils[]{BYTE, SHORT, INTEGER, LONG, FLOAT, DOUBLE, DECIMAL};
   }

   static {
      fieldNumericType.put(Type.BYTE, BYTE);
      fieldNumericType.put(Type.SHORT, SHORT);
      fieldNumericType.put(Type.INTEGER, INTEGER);
      fieldNumericType.put(Type.LONG, LONG);
      fieldNumericType.put(Type.FLOAT, FLOAT);
      fieldNumericType.put(Type.DOUBLE, DOUBLE);
      fieldNumericType.put(Type.DECIMAL, DECIMAL);
      sqlNumericType = new HashMap();
      sqlNumericType.put(ColumnType.SMALLINT, SHORT);
      sqlNumericType.put(ColumnType.TINYINT, SHORT);
      sqlNumericType.put(ColumnType.INT, INTEGER);
      sqlNumericType.put(ColumnType.BIGINT, LONG);
      sqlNumericType.put(ColumnType.REAL, FLOAT);
      sqlNumericType.put(ColumnType.FLOAT, DOUBLE);
      sqlNumericType.put(ColumnType.DECIMAL, DECIMAL);
      sqlNumericType.put(ColumnType.NUMERIC, DECIMAL);
      sqlNumericType.put(ColumnType.MONEY, DECIMAL);
      sqlNumericType.put(ColumnType.SMALLMONEY, DECIMAL);
   }
}
