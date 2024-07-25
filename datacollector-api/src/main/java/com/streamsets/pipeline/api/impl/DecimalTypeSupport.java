package com.streamsets.pipeline.api.impl;

import com.streamsets.pipeline.api.base.Errors;
import java.math.BigDecimal;

public class DecimalTypeSupport extends TypeSupport {
   public BigDecimal convert(Object value) {
      if (value instanceof BigDecimal) {
         return (BigDecimal)value;
      } else if (value instanceof String) {
         return new BigDecimal((String)value);
      } else if (value instanceof Number) {
         return new BigDecimal(value.toString());
      } else {
         throw new TypeSupportConversionException(Errors.API_08, new Object[]{value.getClass().getSimpleName(), value});
      }
   }
}
