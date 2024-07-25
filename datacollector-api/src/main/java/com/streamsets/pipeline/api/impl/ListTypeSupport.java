package com.streamsets.pipeline.api.impl;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.base.Errors;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

public class ListTypeSupport extends TypeSupport {
   public List convert(Object value) {
      if (value instanceof List) {
         return (List)value;
      } else {
         throw new TypeSupportConversionException(Errors.API_12, new Object[]{value.getClass().getSimpleName(), value});
      }
   }

   public Object convert(Object value, TypeSupport targetTypeSupport) {
      if (targetTypeSupport instanceof ListTypeSupport) {
         return value;
      } else if (!(targetTypeSupport instanceof ListMapTypeSupport)) {
         throw new TypeSupportConversionException(Errors.API_13, new Object[]{targetTypeSupport});
      } else {
         List list = (List)value;
         LinkedHashMap listMap = new LinkedHashMap(list.size());

         for(int i = 0; i < list.size(); ++i) {
            listMap.put(Integer.toString(i), (Field)list.get(i));
         }

         return listMap;
      }
   }

   public Object clone(Object value) {
      List list = null;
      if (value != null) {
         list = deepCopy((List)value);
      }

      return list;
   }

   private static List deepCopy(List list) {
      List copy = new ArrayList(list.size());

      for(int i = 0; i < list.size(); ++i) {
         Field field = (Field)list.get(i);
         Utils.checkNotNull(field, Utils.formatL("List has null element at '{}' pos", i));
         copy.add(field.clone());
      }

      return copy;
   }

   public Object create(Object value) {
      return this.clone(value);
   }
}
