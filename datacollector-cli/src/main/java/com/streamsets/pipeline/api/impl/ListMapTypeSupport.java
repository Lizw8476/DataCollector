package com.streamsets.pipeline.api.impl;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.base.Errors;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ListMapTypeSupport extends TypeSupport {
   public LinkedHashMap convert(Object value) {
      if (value instanceof LinkedHashMap) {
         return (LinkedHashMap)value;
      } else if (!(value instanceof List)) {
         if (value instanceof Map) {
            Map map = (Map)value;
            return new LinkedHashMap(map);
         } else {
            throw new TypeSupportConversionException(Errors.API_21, new Object[]{value.getClass().getSimpleName(), value});
         }
      } else {
         List list = (List)value;
         LinkedHashMap listMap = new LinkedHashMap(list.size());

         for(int i = 0; i < list.size(); ++i) {
            listMap.put(Integer.toString(i), (Field)list.get(i));
         }

         return listMap;
      }
   }

   public Object convert(Object value, TypeSupport targetTypeSupport) {
      if (!(targetTypeSupport instanceof ListMapTypeSupport) && !(targetTypeSupport instanceof MapTypeSupport)) {
         if (targetTypeSupport instanceof ListTypeSupport && value instanceof LinkedHashMap) {
            LinkedHashMap listMap = (LinkedHashMap)value;
            return new ArrayList(listMap.values());
         } else {
            throw new TypeSupportConversionException(Errors.API_22, new Object[]{targetTypeSupport});
         }
      } else {
         return value;
      }
   }

   public Object clone(Object value) {
      LinkedHashMap listMap = null;
      if (value != null) {
         listMap = deepCopy((LinkedHashMap)value);
      }

      return listMap;
   }

   private static LinkedHashMap deepCopy(LinkedHashMap listMap) {
      LinkedHashMap copy = new LinkedHashMap(listMap.size());
      Iterator var2 = listMap.entrySet().iterator();

      while(var2.hasNext()) {
         Map.Entry entry = (Map.Entry)var2.next();
         Field field = (Field)entry.getValue();
         Utils.checkNotNull(field, Utils.formatL("ListMap has null element at '{}' pos", entry.getKey()));
         copy.put((String)entry.getKey(), field.clone());
      }

      return copy;
   }

   public Object create(Object value) {
      return this.clone(value);
   }
}
