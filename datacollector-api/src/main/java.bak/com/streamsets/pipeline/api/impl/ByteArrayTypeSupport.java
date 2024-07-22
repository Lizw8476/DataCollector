package com.streamsets.pipeline.api.impl;

import com.streamsets.pipeline.api.base.Errors;

public class ByteArrayTypeSupport extends TypeSupport {
   public byte[] convert(Object value) {
      if (value instanceof byte[]) {
         return (byte[])value;
      } else {
         throw new TypeSupportConversionException(Errors.API_02, new Object[]{value.getClass().getSimpleName(), value});
      }
   }

   public Object convert(Object value, TypeSupport targetTypeSupport) {
      if (targetTypeSupport instanceof ByteArrayTypeSupport) {
         return value;
      } else {
         throw new TypeSupportConversionException(Errors.API_03, new Object[]{targetTypeSupport});
      }
   }

   public Object create(Object value) {
      return this.clone(value);
   }

   public Object get(Object value) {
      return this.clone(value);
   }

   public Object clone(Object value) {
      return ((byte[])value).clone();
   }

   public boolean equals(Object value1, Object value2) {
      return value1 == value2 || value1 != null && value2 != null && arrayEquals((byte[])value1, (byte[])value2);
   }

   private static boolean arrayEquals(byte[] arr1, byte[] arr2) {
      boolean eq = false;
      if (arr1.length == arr2.length) {
         eq = true;

         for(int i = 0; eq && i < arr1.length; ++i) {
            if (arr1[i] != arr2[i]) {
               eq = false;
            }
         }
      }

      return eq;
   }
}
