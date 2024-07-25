package com.streamsets.datacollector.client;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;

public class TypeRef<T> {
   private final Type type = getGenericType(this.getClass());

   private static Type getGenericType(Class<?> klass) {
      Type superclass = klass.getGenericSuperclass();
      if (superclass instanceof Class) {
         throw new RuntimeException("No type parameter provided");
      } else {
         ParameterizedType parameterized = (ParameterizedType)superclass;
         return parameterized.getActualTypeArguments()[0];
      }
   }

   public Type getType() {
      return this.type;
   }
}
