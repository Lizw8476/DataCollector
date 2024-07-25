package com.streamsets.pipeline.lib.util;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import java.math.BigDecimal;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public abstract class FieldUtils {
   public static Field.Type getTypeFromObject(Object result) {
      if (result instanceof Double) {
         return Type.DOUBLE;
      } else if (result instanceof Long) {
         return Type.LONG;
      } else if (result instanceof BigDecimal) {
         return Type.DECIMAL;
      } else if (result instanceof Date) {
         return Type.DATETIME;
      } else if (result instanceof Short) {
         return Type.SHORT;
      } else if (result instanceof Boolean) {
         return Type.BOOLEAN;
      } else if (result instanceof Byte) {
         return Type.BYTE;
      } else if (result instanceof byte[]) {
         return Type.BYTE_ARRAY;
      } else if (result instanceof Character) {
         return Type.CHAR;
      } else if (result instanceof Float) {
         return Type.FLOAT;
      } else if (result instanceof Integer) {
         return Type.INTEGER;
      } else if (result instanceof String) {
         return Type.STRING;
      } else if (result instanceof LinkedHashMap) {
         return Type.LIST_MAP;
      } else if (result instanceof Map) {
         return Type.MAP;
      } else {
         return result instanceof List ? Type.LIST : Type.STRING;
      }
   }
}
