package com.streamsets.pipeline.api.impl;

import com.streamsets.pipeline.api.FileRef;
import com.streamsets.pipeline.api.base.Errors;

public class FileRefTypeSupport extends TypeSupport {
   public Object create(Object value) {
      return this.clone(value);
   }

   public FileRef convert(Object value) {
      if (value instanceof FileRef) {
         return (FileRef)value;
      } else {
         throw new TypeSupportConversionException(Errors.API_23, new Object[]{value.getClass().getName()});
      }
   }

   public Object convert(Object value, TypeSupport targetTypeSupport) {
      if (targetTypeSupport instanceof FileRefTypeSupport) {
         return value;
      } else {
         throw new TypeSupportConversionException(Errors.API_24, new Object[]{targetTypeSupport});
      }
   }

   public Object clone(Object value) {
      return value;
   }
}
