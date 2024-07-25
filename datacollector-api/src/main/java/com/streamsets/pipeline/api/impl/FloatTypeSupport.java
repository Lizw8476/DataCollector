package com.streamsets.pipeline.api.impl;

import com.streamsets.pipeline.api.base.Errors;

public class FloatTypeSupport extends TypeSupport {
   public Float convert(Object value) {
      if (value instanceof Float) {
         return (Float)value;
      } else if (value instanceof String) {
         return Float.parseFloat((String)value);
      } else if (value instanceof Short) {
         return ((Short)value).floatValue();
      } else if (value instanceof Integer) {
         return ((Integer)value).floatValue();
      } else if (value instanceof Byte) {
         return ((Byte)value).floatValue();
      } else if (value instanceof Long) {
         return ((Long)value).floatValue();
      } else if (value instanceof Double) {
         return ((Double)value).floatValue();
      } else if (value instanceof Number) {
         return ((Number)value).floatValue();
      } else {
         throw new TypeSupportConversionException(Errors.API_10, new Object[]{value.getClass().getSimpleName(), value});
      }
   }
}
