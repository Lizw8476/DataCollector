package com.streamsets.pipeline.lib.jdbc.typesupport;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcStageCheckedException;
import com.streamsets.pipeline.lib.jdbc.schemawriter.JdbcSchemaWriter;
import java.util.HashMap;
import java.util.Map;

public final class DecimalJdbcTypeSupport extends PrimitiveJdbcTypeSupport {
   public static final String SCALE = "scale";
   public static final String PRECISION = "precision";
   private static final int MAX_SCALE_PRECISION = 38;

   protected Field generateExtraInfoFieldForMetadataRecord(JdbcTypeInfo JdbcTypeInfo) {
      Map extraInfo = new HashMap();
      DecimalTypeInfo decimalTypeInfo = (DecimalTypeInfo)JdbcTypeInfo;
      extraInfo.put("scale", Field.create(decimalTypeInfo.getScale()));
      extraInfo.put("precision", Field.create(decimalTypeInfo.getPrecision()));
      return Field.create(extraInfo);
   }

   protected DecimalTypeInfo generateJdbcTypeInfoFromMetadataField(JdbcType type, Field JdbcTypeField, JdbcSchemaWriter schemaWriter) throws JdbcStageCheckedException {
      Map extraInfo = JdbcTypeField.getValueAsMap();
      if (!extraInfo.containsKey("scale")) {
         throw new JdbcStageCheckedException(JdbcErrors.JDBC_207, new Object[]{"scale", JdbcTypeField});
      } else if (!extraInfo.containsKey("precision")) {
         throw new JdbcStageCheckedException(JdbcErrors.JDBC_207, new Object[]{"precision", JdbcTypeField});
      } else {
         int scale = ((Field)extraInfo.get("scale")).getValueAsInteger();
         int precision = ((Field)extraInfo.get("precision")).getValueAsInteger();
         return new DecimalTypeInfo(schemaWriter, precision, scale);
      }
   }

   public DecimalTypeInfo generateJdbcTypeInfoFromResultSet(String JdbcTypeString, JdbcSchemaWriter schemaWriter) throws JdbcStageCheckedException {
      JdbcType type = JdbcType.prefixMatch(JdbcTypeString);
      if (type != JdbcType.DECIMAL) {
         throw new JdbcStageCheckedException(JdbcErrors.JDBC_206, new Object[]{JdbcTypeString});
      } else {
         String scalePrecision = JdbcTypeString.substring(type.name().length() + 1, JdbcTypeString.length() - 1);
         String[] split = scalePrecision.split(",");
         if (split.length != 2) {
            throw new JdbcStageCheckedException(JdbcErrors.JDBC_206, new Object[]{JdbcTypeString});
         } else {
            int precision = Integer.parseInt(split[0]);
            int scale = Integer.parseInt(split[1]);
            return new DecimalTypeInfo(schemaWriter, precision, scale);
         }
      }
   }

   private static int getScale(Object... auxillaryArgs) {
      return auxillaryArgs != null ? (Integer)auxillaryArgs[1] : 38;
   }

   private static int getPrecision(Object... auxillaryArgs) {
      return auxillaryArgs != null ? (Integer)auxillaryArgs[0] : 38;
   }

   public DecimalTypeInfo generateJdbcTypeInfoFromRecordField(Field field, JdbcSchemaWriter schemaWriter, Object... auxillaryArgs) throws JdbcStageCheckedException {
      int precision = getPrecision(auxillaryArgs);
      int scale = getScale(auxillaryArgs);
      return new DecimalTypeInfo(schemaWriter, precision, scale);
   }

   public DecimalTypeInfo createTypeInfo(JdbcType jdbcType, JdbcSchemaWriter schemaWriter, Object... auxillaryArgs) {
      return new DecimalTypeInfo(schemaWriter, getPrecision(auxillaryArgs), getScale(auxillaryArgs));
   }

   public static class DecimalTypeInfo extends PrimitiveJdbcTypeSupport.PrimitiveJdbcTypeInfo {
      private int precision;
      private int scale;

      public DecimalTypeInfo(JdbcSchemaWriter schemaWriter, int precision, int scale) {
         super(JdbcType.DECIMAL, schemaWriter);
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
         return super.toString() + "(" + this.precision + "," + this.scale + ")";
      }
   }
}
