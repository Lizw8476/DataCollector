package com.streamsets.pipeline.api.impl;

import com.streamsets.pipeline.api.base.Errors;

public class DoubleTypeSupport extends TypeSupport {
   public Double convert(Object value) {
      if (value instanceof Double) {
         return (Double)value;
      } else if (value instanceof String) {
         return Double.parseDouble((String)value);
      } else if (value instanceof Short) {
         return ((Short)value).doubleValue();
      } else if (value instanceof Integer) {
         return ((Integer)value).doubleValue();
      } else if (value instanceof Byte) {
         return ((Byte)value).doubleValue();
      } else if (value instanceof Long) {
         return ((Long)value).doubleValue();
      } else if (value instanceof Float) {
         return ((Float)value).doubleValue();
      } else if (value instanceof Number) {
         return ((Number)value).doubleValue();
      } else {
         throw new TypeSupportConversionException(Errors.API_09, new Object[]{value.getClass().getSimpleName(), value});
      }
   }
}
