package com.streamsets.pipeline.stage.lib.hive.typesupport;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.stage.lib.hive.Errors;
import com.streamsets.pipeline.stage.lib.hive.exceptions.HiveStageCheckedException;

public enum HiveType {
   BOOLEAN(new PrimitiveHiveTypeSupport()),
   DATE(new PrimitiveHiveTypeSupport()),
   TIMESTAMP(new PrimitiveHiveTypeSupport()),
   INT(new PrimitiveHiveTypeSupport()),
   BIGINT(new PrimitiveHiveTypeSupport()),
   FLOAT(new PrimitiveHiveTypeSupport()),
   DOUBLE(new PrimitiveHiveTypeSupport()),
   DECIMAL(new DecimalHiveTypeSupport()),
   BINARY(new PrimitiveHiveTypeSupport()),
   STRING(new PrimitiveHiveTypeSupport());

   HiveTypeSupport support;

   private HiveType(HiveTypeSupport support) {
      this.support = support;
   }

   public HiveTypeSupport getSupport() {
      return this.support;
   }

   public static HiveType getHiveTypeforFieldType(Field.Type fieldType) throws HiveStageCheckedException {
      switch (fieldType) {
         case BOOLEAN:
            return BOOLEAN;
         case DATETIME:
            return TIMESTAMP;
         case DATE:
            return DATE;
         case INTEGER:
            return INT;
         case LONG:
            return BIGINT;
         case FLOAT:
            return FLOAT;
         case DOUBLE:
            return DOUBLE;
         case DECIMAL:
            return DECIMAL;
         case STRING:
            return STRING;
         case BYTE_ARRAY:
            return BINARY;
         default:
            throw new HiveStageCheckedException(Errors.HIVE_19, new Object[]{fieldType});
      }
   }

   public static Field.Type getFieldTypeForHiveType(HiveType hiveType) throws HiveStageCheckedException {
      switch (hiveType) {
         case BOOLEAN:
            return Type.BOOLEAN;
         case DATE:
            return Type.DATE;
         case TIMESTAMP:
            return Type.DATETIME;
         case INT:
            return Type.INTEGER;
         case BIGINT:
            return Type.LONG;
         case FLOAT:
            return Type.FLOAT;
         case DOUBLE:
            return Type.DOUBLE;
         case DECIMAL:
            return Type.DECIMAL;
         case BINARY:
            return Type.BYTE_ARRAY;
         case STRING:
            return Type.STRING;
         default:
            throw new HiveStageCheckedException(Errors.HIVE_19, new Object[]{hiveType});
      }
   }

   public static HiveType getHiveTypeFromString(String hiveTypeString) {
      return valueOf(hiveTypeString.toUpperCase());
   }

   public static HiveType prefixMatch(String hiveTypeString) throws HiveStageCheckedException {
      HiveType[] var1 = values();
      int var2 = var1.length;

      for(int var3 = 0; var3 < var2; ++var3) {
         HiveType hiveType = var1[var3];
         if (hiveTypeString.toUpperCase().startsWith(hiveType.name().toUpperCase())) {
            return hiveType;
         }
      }

      throw new HiveStageCheckedException(Errors.HIVE_01, new Object[]{"Invalid Hive Type Definition: {} " + hiveTypeString});
   }

   // $FF: synthetic method
   private static HiveType[] $values() {
      return new HiveType[]{BOOLEAN, DATE, TIMESTAMP, INT, BIGINT, FLOAT, DOUBLE, DECIMAL, BINARY, STRING};
   }
}
