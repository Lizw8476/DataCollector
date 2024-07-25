package com.streamsets.pipeline.stage.lib.hive.typesupport;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.lib.hive.Errors;
import com.streamsets.pipeline.stage.lib.hive.exceptions.HiveStageCheckedException;
import java.util.HashMap;
import java.util.Map;

public final class DecimalHiveTypeSupport extends PrimitiveHiveTypeSupport {
   public static final String SCALE = "scale";
   public static final String PRECISION = "precision";
   private static final int MAX_SCALE_PRECISION = 38;

   protected Field generateExtraInfoFieldForMetadataRecord(HiveTypeInfo hiveTypeInfo) {
      Map extraInfo = new HashMap();
      DecimalTypeInfo decimalTypeInfo = (DecimalTypeInfo)hiveTypeInfo;
      extraInfo.put("scale", Field.create(decimalTypeInfo.getScale()));
      extraInfo.put("precision", Field.create(decimalTypeInfo.getPrecision()));
      return Field.create(extraInfo);
   }

   protected DecimalTypeInfo generateHiveTypeInfoFromMetadataField(HiveType type, String comment, Field hiveTypeField) throws HiveStageCheckedException {
      Map extraInfo = hiveTypeField.getValueAsMap();
      if (!extraInfo.containsKey("scale")) {
         throw new HiveStageCheckedException(Errors.HIVE_01, new Object[]{Utils.format("Missing {} in field {}", new Object[]{"scale", hiveTypeField})});
      } else if (!extraInfo.containsKey("precision")) {
         throw new HiveStageCheckedException(Errors.HIVE_01, new Object[]{Utils.format("Missing {} in field {}", new Object[]{"precision", hiveTypeField})});
      } else {
         int scale = ((Field)extraInfo.get("scale")).getValueAsInteger();
         int precision = ((Field)extraInfo.get("precision")).getValueAsInteger();
         return new DecimalTypeInfo(comment, precision, scale);
      }
   }

   public DecimalTypeInfo generateHiveTypeInfoFromResultSet(String hiveTypeString) throws HiveStageCheckedException {
      HiveType type = HiveType.prefixMatch(hiveTypeString);
      if (type != HiveType.DECIMAL) {
         throw new HiveStageCheckedException(Errors.HIVE_01, new Object[]{"Invalid Column Type Definition: " + hiveTypeString});
      } else {
         String scalePrecision = hiveTypeString.substring(type.name().length() + 1, hiveTypeString.length() - 1);
         String[] split = scalePrecision.split(",");
         if (split.length != 2) {
            throw new HiveStageCheckedException(Errors.HIVE_01, new Object[]{"Invalid Column Type Definition: " + hiveTypeString});
         } else {
            int precision = Integer.parseInt(split[0]);
            int scale = Integer.parseInt(split[1]);
            return new DecimalTypeInfo("", precision, scale);
         }
      }
   }

   private static int getScale(Object... auxillaryArgs) {
      return auxillaryArgs != null ? (Integer)auxillaryArgs[1] : 38;
   }

   private static int getPrecision(Object... auxillaryArgs) {
      return auxillaryArgs != null ? (Integer)auxillaryArgs[0] : 38;
   }

   public DecimalTypeInfo generateHiveTypeInfoFromRecordField(Field field, String comment, Object... auxillaryArgs) throws HiveStageCheckedException {
      int precision = getPrecision(auxillaryArgs);
      int scale = getScale(auxillaryArgs);
      return new DecimalTypeInfo(comment, precision, scale);
   }

   public DecimalTypeInfo createTypeInfo(HiveType hiveType, String comment, Object... auxillaryArgs) {
      return new DecimalTypeInfo(comment, getPrecision(auxillaryArgs), getScale(auxillaryArgs));
   }

   public static class DecimalTypeInfo extends PrimitiveHiveTypeSupport.PrimitiveHiveTypeInfo {
      private int precision;
      private int scale;

      public DecimalTypeInfo(String comment, int precision, int scale) {
         super(HiveType.DECIMAL, comment);
         this.precision = precision;
         this.scale = scale;
      }

      public int getScale() {
         return this.scale;
      }

      public int getPrecision() {
         return this.precision;
      }

      public boolean equals(Object o) {
         if (this == o) {
            return true;
         } else if (o != null && this.getClass() == o.getClass()) {
            if (!super.equals(o)) {
               return false;
            } else {
               DecimalTypeInfo that = (DecimalTypeInfo)o;
               if (this.scale != that.scale) {
                  return false;
               } else {
                  return this.precision == that.precision;
               }
            }
         } else {
            return false;
         }
      }

      public int hashCode() {
         int result = super.hashCode();
         result = 31 * result + this.scale;
         result = 31 * result + this.precision;
         return result;
      }

      public String toString() {
         return this.hiveType.name() + "(" + this.precision + "," + this.scale + ")";
      }
   }
}
