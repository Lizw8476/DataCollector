package com.streamsets.pipeline.api.impl;

import com.streamsets.pipeline.api.base.Errors;

public class CharTypeSupport extends TypeSupport {
   public Character convert(Object value) {
      if (value instanceof Character) {
         return (Character)value;
      } else {
         if (value instanceof String) {
            String s = (String)value;
            if (s.length() > 0) {
               return s.charAt(0);
            }
         }

         throw new TypeSupportConversionException(Errors.API_05, new Object[]{value.getClass().getSimpleName(), value});
      }
   }
}
