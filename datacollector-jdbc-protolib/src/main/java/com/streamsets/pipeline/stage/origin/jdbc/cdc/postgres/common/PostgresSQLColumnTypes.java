package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common;

import com.google.common.collect.ImmutableMap;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PostgresSQLColumnTypes {
   private static final Pattern SPECIFICS_IN = Pattern.compile("\\(.*?\\)", 2);
   private static final String SPECIFICS_OUT = "";
   private static final String SPACES_IN = " {2,}";
   private static final String SPACES_OUT = " ";
   public static final Map typeToField;

   public static String normalizePostgresName(String name) {
      Matcher matcher = SPECIFICS_IN.matcher(name);
      return matcher.replaceAll("").replaceAll(" {2,}", " ").toLowerCase().trim();
   }

   public static Field.Type findJdbcTypeForPostgresName(String name) throws IllegalArgumentException {
      Field.Type type = (Field.Type)typeToField.get(normalizePostgresName(name));
      if (type == null) {
         throw new IllegalArgumentException(name);
      } else {
         return type;
      }
   }

   public static Field convertToField(String name, Field value) throws IllegalArgumentException {
      Field.Type type = findJdbcTypeForPostgresName(name);
      Field field;
      if (value.getValue() == null) {
         field = Field.create(type, null);
      } else {
         switch (type) {
            case BYTE_ARRAY:
               if (value.getType() == Type.STRING) {
                  field = Field.create(type, value.getValueAsString().getBytes());
               } else {
                  field = Field.create(type, value.getValueAsByteArray());
               }
               break;
            case BOOLEAN:
               field = Field.create(type, value.getValueAsBoolean());
               break;
            case CHAR:
            case STRING:
               field = Field.create(type, value.getValueAsString());
               break;
            case DATE:
               field = Field.create(type, value.getValueAsDate());
               break;
            case DATETIME:
               field = Field.create(type, value.getValueAsDatetime());
               break;
            case DECIMAL:
               field = Field.create(type, value.getValueAsDecimal());
               break;
            case DOUBLE:
               field = Field.create(type, value.getValueAsDouble());
               break;
            case FLOAT:
               field = Field.create(type, value.getValueAsFloat());
               break;
            case INTEGER:
               field = Field.create(type, value.getValueAsInteger());
               break;
            case LONG:
               field = Field.create(type, value.getValueAsLong());
               break;
            case SHORT:
               field = Field.create(type, value.getValueAsShort());
               break;
            case TIME:
               field = Field.create(type, value.getValueAsTime());
               break;
            case ZONED_DATETIME:
               field = Field.create(type, value.getValueAsZonedDateTime());
               break;
            default:
               throw new IllegalArgumentException(name + " :: " + value);
         }
      }

      return field;
   }

   static {
      typeToField = ImmutableMap.builder().put("bigint", Type.LONG).put("int8", Type.LONG).put("bigserial", Type.LONG).put("serial8", Type.LONG).put("bit", Type.STRING).put("bit varying", Type.STRING).put("varbit", Type.STRING).put("boolean", Type.BOOLEAN).put("bool", Type.BOOLEAN).put("bytea", Type.BYTE_ARRAY).put("character", Type.STRING).put("char", Type.STRING).put("character varying", Type.STRING).put("varchar", Type.STRING).put("date", Type.DATE).put("double precision", Type.DOUBLE).put("float8", Type.DOUBLE).put("integer", Type.INTEGER).put("int", Type.INTEGER).put("int4", Type.INTEGER).put("numeric", Type.DECIMAL).put("decimal", Type.DECIMAL).put("real", Type.FLOAT).put("float4", Type.FLOAT).put("smallint", Type.SHORT).put("int2", Type.SHORT).put("smallserial", Type.SHORT).put("serial2", Type.SHORT).put("serial", Type.INTEGER).put("serial4", Type.INTEGER).put("text", Type.STRING).put("time", Type.TIME).put("time without time zone", Type.TIME).put("time with time zone", Type.TIME).put("timetz", Type.TIME).put("timestamp", Type.DATETIME).put("timestamp without time zone", Type.DATETIME).put("timestamp with time zone", Type.ZONED_DATETIME).put("timestamptz", Type.ZONED_DATETIME).build();
   }
}
