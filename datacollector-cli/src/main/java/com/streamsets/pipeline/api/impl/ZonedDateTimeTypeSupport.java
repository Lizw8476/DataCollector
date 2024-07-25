package com.streamsets.pipeline.api.impl;

import com.streamsets.pipeline.api.base.Errors;
import java.time.ZonedDateTime;
import java.time.format.DateTimeParseException;

public class ZonedDateTimeTypeSupport extends TypeSupport {
   public ZonedDateTime convert(Object value) {
      if (value instanceof ZonedDateTime) {
         return (ZonedDateTime)value;
      } else {
         try {
            Utils.checkArgument(value instanceof String, Utils.format(Errors.API_25.getMessage(), value.getClass().getSimpleName(), value));
            return Utils.parseZoned((String)value);
         } catch (DateTimeParseException var3) {
            throw new TypeSupportConversionException(Errors.API_26, new Object[]{value});
         }
      }
   }

   public Object create(Object value) {
      return this.clone(value);
   }

   public Object get(Object value) {
      return this.clone(value);
   }

   public Object clone(Object value) {
      return value;
   }
}
