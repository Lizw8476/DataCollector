package com.streamsets.pipeline.api.impl;

import com.streamsets.pipeline.api.base.Errors;

public class IntegerTypeSupport extends TypeSupport {
   public Integer convert(Object value) {
      if (value instanceof Integer) {
         return (Integer)value;
      } else if (value instanceof String) {
         return Integer.parseInt((String)value);
      } else if (value instanceof Short) {
         return ((Short)value).intValue();
      } else if (value instanceof Long) {
         return ((Long)value).intValue();
      } else if (value instanceof Byte) {
         return ((Byte)value).intValue();
      } else if (value instanceof Float) {
         return ((Float)value).intValue();
      } else if (value instanceof Double) {
         return ((Double)value).intValue();
      } else if (value instanceof Number) {
         return ((Number)value).intValue();
      } else {
         throw new TypeSupportConversionException(Errors.API_11, new Object[]{value.getClass().getSimpleName(), value});
      }
   }
}
