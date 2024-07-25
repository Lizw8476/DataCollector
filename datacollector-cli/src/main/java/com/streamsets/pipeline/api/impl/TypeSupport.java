package com.streamsets.pipeline.api.impl;

public abstract class TypeSupport {
   public abstract Object convert(Object var1);

   public Object convert(Object value, TypeSupport targetTypeSupport) {
      return targetTypeSupport.convert(value);
   }

   public Object create(Object value) {
      return value;
   }

   public Object get(Object value) {
      return value;
   }

   public Object clone(Object value) {
      return value;
   }

   public boolean equals(Object value1, Object value2) {
      return value1 == value2 || value1 != null && value2 != null && value1.equals(value2);
   }
}
