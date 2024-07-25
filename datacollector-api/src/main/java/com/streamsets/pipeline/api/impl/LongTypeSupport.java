package com.streamsets.pipeline.api.impl;

import com.streamsets.pipeline.api.base.Errors;
import java.util.Date;

public class LongTypeSupport extends TypeSupport {
   public Long convert(Object value) {
      if (value instanceof Long) {
         return (Long)value;
      } else if (value instanceof String) {
         return Long.parseLong((String)value);
      } else if (value instanceof Short) {
         return ((Short)value).longValue();
      } else if (value instanceof Integer) {
         return ((Integer)value).longValue();
      } else if (value instanceof Byte) {
         return ((Byte)value).longValue();
      } else if (value instanceof Float) {
         return ((Float)value).longValue();
      } else if (value instanceof Double) {
         return ((Double)value).longValue();
      } else if (value instanceof Number) {
         return ((Number)value).longValue();
      } else if (value instanceof Date) {
         return ((Date)value).getTime();
      } else {
         throw new TypeSupportConversionException(Errors.API_14, new Object[]{value.getClass().getSimpleName(), value});
      }
   }
}
