package com.streamsets.pipeline.api.impl;

import com.streamsets.pipeline.api.FileRef;
import com.streamsets.pipeline.api.base.Errors;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;

public class StringTypeSupport extends TypeSupport {
   public String convert(Object value) {
      if (value instanceof String) {
         return (String)value;
      } else if (!(value instanceof Map) && !(value instanceof List) && !(value instanceof byte[]) && !(value instanceof FileRef)) {
         return value instanceof ZonedDateTime ? Utils.format((ZonedDateTime)value) : value.toString();
      } else {
         throw new TypeSupportConversionException(Errors.API_18, new Object[0]);
      }
   }
}
