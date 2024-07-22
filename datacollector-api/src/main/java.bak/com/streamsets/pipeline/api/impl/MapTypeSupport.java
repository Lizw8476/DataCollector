package com.streamsets.pipeline.api.impl;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.base.Errors;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

public class MapTypeSupport extends TypeSupport {
   public Map convert(Object value) {
      if (value instanceof Map) {
         return (Map)value;
      } else {
         throw new TypeSupportConversionException(Errors.API_15, new Object[]{value.getClass().getSimpleName(), value});
      }
   }

   public Object convert(Object value, TypeSupport targetTypeSupport) {
      if (!(targetTypeSupport instanceof MapTypeSupport) && !(targetTypeSupport instanceof ListMapTypeSupport)) {
         throw new TypeSupportConversionException(Errors.API_16, new Object[]{targetTypeSupport});
      } else {
         return value;
      }
   }

   public Object clone(Object value) {
      Map map = null;
      if (value != null) {
         map = deepCopy((Map)value);
      }

      return map;
   }

   private static Map deepCopy(Map map) {
      Map copy = new LinkedHashMap();
      Iterator var2 = map.entrySet().iterator();

      while(var2.hasNext()) {
         Map.Entry entry = (Map.Entry)var2.next();
         String name = (String)entry.getKey();
         Utils.checkNotNull(name, "Map cannot have null keys");
         Utils.checkNotNull((Field)entry.getValue(), Utils.formatL("Map cannot have null values, key '{}'", name));
         copy.put((String)entry.getKey(), ((Field)entry.getValue()).clone());
      }

      return copy;
   }

   public Object create(Object value) {
      return this.clone(value);
   }
}
