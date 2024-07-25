package com.streamsets.pipeline.api.impl;

import com.streamsets.pipeline.api.base.Errors;
import java.math.BigDecimal;

public class BooleanTypeSupport extends TypeSupport {
   public Boolean convert(Object value) {
      if (value instanceof Boolean) {
         return (Boolean)value;
      } else if (value instanceof String) {
         return Boolean.valueOf((String)value);
      } else if (value instanceof Integer) {
         return (Integer)value != 0;
      } else if (value instanceof Long) {
         return (Long)value != 0L;
      } else if (value instanceof Short) {
         return (Short)value != 0;
      } else if (value instanceof Byte) {
         return (Byte)value != 0;
      } else if (value instanceof Float) {
         return (Float)value != 0.0F;
      } else if (value instanceof Double) {
         return (Double)value != 0.0;
      } else if (value instanceof BigDecimal) {
         return !value.equals(BigDecimal.ZERO);
      } else {
         throw new TypeSupportConversionException(Errors.API_01, new Object[]{value.getClass().getSimpleName(), value});
      }
   }
}
