package com.streamsets.pipeline.api.impl;

import com.streamsets.pipeline.api.base.Errors;

public class ShortTypeSupport extends TypeSupport {
   public Short convert(Object value) {
      if (value instanceof Short) {
         return (Short)value;
      } else if (value instanceof String) {
         return Short.parseShort((String)value);
      } else if (value instanceof Integer) {
         return ((Integer)value).shortValue();
      } else if (value instanceof Long) {
         return ((Long)value).shortValue();
      } else if (value instanceof Byte) {
         return ((Byte)value).shortValue();
      } else if (value instanceof Float) {
         return ((Float)value).shortValue();
      } else if (value instanceof Double) {
         return ((Double)value).shortValue();
      } else if (value instanceof Number) {
         return ((Number)value).shortValue();
      } else {
         throw new TypeSupportConversionException(Errors.API_17, new Object[]{value.getClass().getSimpleName(), value});
      }
   }
}
