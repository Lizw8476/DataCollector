package com.streamsets.pipeline.api.impl;

import com.streamsets.pipeline.api.base.Errors;
import java.text.ParseException;
import java.util.Date;

public class DateTypeSupport extends TypeSupport {
   public Date convert(Object value) {
      if (value instanceof Date) {
         return (Date)value;
      } else if (value instanceof String) {
         try {
            return Utils.parse((String)value);
         } catch (ParseException var3) {
            throw new TypeSupportConversionException(Errors.API_06, new Object[]{value});
         }
      } else if (value instanceof Long) {
         return new Date((Long)value);
      } else if (value instanceof Integer) {
         return new Date((long)(Integer)value);
      } else {
         throw new TypeSupportConversionException(Errors.API_07, new Object[]{value.getClass().getSimpleName(), value});
      }
   }

   public Object create(Object value) {
      return this.clone(value);
   }

   public Object get(Object value) {
      return this.clone(value);
   }

   public Object clone(Object value) {
      return new Date(((Date)value).getTime());
   }
}
