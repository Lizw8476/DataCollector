package com.streamsets.pipeline.api.impl;

import com.streamsets.pipeline.api.base.Errors;

public class ByteTypeSupport extends TypeSupport {
   public Byte convert(Object value) {
      if (value instanceof Byte) {
         return (Byte)value;
      } else if (value instanceof String) {
         return Byte.parseByte((String)value);
      } else if (value instanceof Integer) {
         return ((Integer)value).byteValue();
      } else if (value instanceof Long) {
         return ((Long)value).byteValue();
      } else if (value instanceof Short) {
         return ((Short)value).byteValue();
      } else if (value instanceof Float) {
         return ((Float)value).byteValue();
      } else if (value instanceof Double) {
         return ((Double)value).byteValue();
      } else if (value instanceof Number) {
         return ((Number)value).byteValue();
      } else {
         throw new TypeSupportConversionException(Errors.API_04, new Object[]{value.getClass().getSimpleName(), value});
      }
   }
}
