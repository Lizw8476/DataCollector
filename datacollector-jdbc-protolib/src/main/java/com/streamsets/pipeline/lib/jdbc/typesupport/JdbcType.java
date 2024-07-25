package com.streamsets.pipeline.lib.jdbc.typesupport;

import com.google.common.collect.ImmutableMap;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcStageCheckedException;
import java.util.Map;

public enum JdbcType {
   BOOLEAN(new PrimitiveJdbcTypeSupport()),
   CHAR(new PrimitiveJdbcTypeSupport()),
   DATE(new PrimitiveJdbcTypeSupport()),
   TIMESTAMP_WITH_TIME_ZONE(new PrimitiveJdbcTypeSupport()),
   TIMESTAMP(new PrimitiveJdbcTypeSupport()),
   TIME(new PrimitiveJdbcTypeSupport()),
   SHORT(new PrimitiveJdbcTypeSupport()),
   INTEGER(new PrimitiveJdbcTypeSupport()),
   BIGINT(new PrimitiveJdbcTypeSupport()),
   FLOAT(new PrimitiveJdbcTypeSupport()),
   DOUBLE(new PrimitiveJdbcTypeSupport()),
   DECIMAL(new DecimalJdbcTypeSupport()),
   BINARY(new PrimitiveJdbcTypeSupport()),
   VARCHAR(new PrimitiveJdbcTypeSupport());

   static Map sqlToJdbcType = ImmutableMap.builder().put(16, BOOLEAN).put(-7, BOOLEAN).put(1, CHAR).put(91, DATE).put(93, TIMESTAMP).put(2014, TIMESTAMP_WITH_TIME_ZONE).put(92, TIME).put(4, INTEGER).put(-5, BIGINT).put(6, FLOAT).put(7, FLOAT).put(5, SHORT).put(8, DOUBLE).put(2, DECIMAL).put(3, DECIMAL).put(-2, BINARY).put(12, VARCHAR).build();
   JdbcTypeSupport support;

   private JdbcType(JdbcTypeSupport support) {
      this.support = support;
   }

   public JdbcTypeSupport getSupport() {
      return this.support;
   }

   public static JdbcType getJdbcTypeForFieldType(Field.Type fieldType) throws JdbcStageCheckedException {
      switch (fieldType) {
         case BOOLEAN:
            return BOOLEAN;
         case CHAR:
            return CHAR;
         case DATE:
            return DATE;
         case DATETIME:
            return TIMESTAMP;
         case ZONED_DATETIME:
            return TIMESTAMP_WITH_TIME_ZONE;
         case TIME:
            return TIME;
         case SHORT:
            return SHORT;
         case INTEGER:
            return INTEGER;
         case LONG:
            return BIGINT;
         case FLOAT:
            return FLOAT;
         case DOUBLE:
            return DOUBLE;
         case DECIMAL:
            return DECIMAL;
         case STRING:
            return VARCHAR;
         case BYTE_ARRAY:
            return BINARY;
         default:
            throw new JdbcStageCheckedException(JdbcErrors.JDBC_36, new Object[]{fieldType});
      }
   }

   public static Field.Type getFieldTypeForJdbcType(JdbcType JdbcType) throws JdbcStageCheckedException {
      switch (JdbcType) {
         case BOOLEAN:
            return Type.BOOLEAN;
         case CHAR:
            return Type.CHAR;
         case DATE:
            return Type.DATE;
         case TIMESTAMP:
            return Type.DATETIME;
         case TIMESTAMP_WITH_TIME_ZONE:
            return Type.ZONED_DATETIME;
         case TIME:
            return Type.TIME;
         case SHORT:
            return Type.SHORT;
         case INTEGER:
            return Type.INTEGER;
         case BIGINT:
            return Type.LONG;
         case FLOAT:
            return Type.FLOAT;
         case DOUBLE:
            return Type.DOUBLE;
         case DECIMAL:
            return Type.DECIMAL;
         case VARCHAR:
            return Type.STRING;
         case BINARY:
            return Type.BYTE_ARRAY;
         default:
            throw new JdbcStageCheckedException(JdbcErrors.JDBC_36, new Object[]{JdbcType});
      }
   }

   public static JdbcType getJdbcTypeFromString(String JdbcTypeString) {
      return valueOf(JdbcTypeString.toUpperCase());
   }

   public static JdbcType prefixMatch(String JdbcTypeString) throws JdbcStageCheckedException {
      JdbcType[] var1 = values();
      int var2 = var1.length;

      for(int var3 = 0; var3 < var2; ++var3) {
         JdbcType JdbcType = var1[var3];
         if (JdbcTypeString.toUpperCase().startsWith(JdbcType.name().replace("_", " ").toUpperCase())) {
            return JdbcType;
         }
      }

      throw new JdbcStageCheckedException(JdbcErrors.JDBC_206, new Object[]{JdbcTypeString});
   }

   public static JdbcType valueOf(String postgreType, int sqlType) {
      return "timestamptz".equalsIgnoreCase(postgreType) ? TIMESTAMP_WITH_TIME_ZONE : (JdbcType)sqlToJdbcType.get(sqlType);
   }

   // $FF: synthetic method
   private static JdbcType[] $values() {
      return new JdbcType[]{BOOLEAN, CHAR, DATE, TIMESTAMP_WITH_TIME_ZONE, TIMESTAMP, TIME, SHORT, INTEGER, BIGINT, FLOAT, DOUBLE, DECIMAL, BINARY, VARCHAR};
   }
}
