package com.streamsets.pipeline.spark;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class RecordCloner {
   private static final String LIST = "LIST";
   private static final String LIST_MAP = "LIST_MAP";
   private static final String MAP = "MAP";
   private static final String DATE = "DATE";
   private static final String DATETIME = "DATETIME";
   private static final String TIME = "TIME";
   private static final String FILE_REF = "FILE_REF";

   private RecordCloner() {
   }

   public static Object clone(Object record) {
      try {
         Class recordClass = record.getClass();
         Object header = recordClass.getMethod("getHeader").invoke(record);
         Map headers = (Map)header.getClass().getMethod("getAllAttributes").invoke(header);
         Object field = recordClass.getMethod("get").invoke(record);
         Class recordClassCl = Class.forName("com.streamsets.datacollector.record.RecordImpl");
         Class headerClassCl = Class.forName("com.streamsets.datacollector.record.HeaderImpl");
         Object newHeader = headerClassCl.newInstance();
         headerClassCl.getMethod("overrideUserAndSystemAttributes", Map.class).invoke(newHeader, headers);
         Field resultField = cloneField(field);
         return recordClassCl.getConstructor(headerClassCl, Field.class).newInstance(newHeader, resultField);
      } catch (Exception var9) {
         throw new RuntimeException(var9);
      }
   }

   public static Field cloneField(Object field) throws Exception {
      Object fieldType = field.getClass().getMethod("getType").invoke(field);
      String fieldTypeName = (String)fieldType.getClass().getMethod("name").invoke(fieldType);
      Utils.checkArgument(!"FILE_REF".equals(fieldTypeName), "FILE_REF is not supported in Cluster Mode");
      Iterator var5;
      if (!"MAP".equals(fieldTypeName) && !"LIST_MAP".equals(fieldTypeName)) {
         if ("LIST".equals(fieldTypeName)) {
            List fields = (List)field.getClass().getMethod("getValueAsList").invoke(field);
            List listData = fields == null ? null : new ArrayList();
            if (fields != null) {
               var5 = fields.iterator();

               while(var5.hasNext()) {
                  Object fieldEntry = var5.next();
                  listData.add(cloneField(fieldEntry));
               }
            }

            return Field.create(listData);
         } else if (!"DATE".equals(fieldTypeName) && !"DATETIME".equals(fieldTypeName) && !"TIME".equals(fieldTypeName)) {
            Object val = field.getClass().getMethod("getValue").invoke(field);
            return Field.create(Type.valueOf(fieldTypeName), val);
         } else {
            Date val = (Date)field.getClass().getMethod("getValueAsDatetime").invoke(field);
            if ("DATETIME".equals(fieldTypeName)) {
               return Field.createDatetime(val);
            } else {
               return "DATE".equals(fieldTypeName) ? Field.createDate(val) : Field.createTime(val);
            }
         }
      } else {
         Map fields = (Map)field.getClass().getMethod("getValueAsMap").invoke(field);
         LinkedHashMap mapData = fields == null ? null : new LinkedHashMap();
         if (fields != null) {
            var5 = fields.entrySet().iterator();

            while(var5.hasNext()) {
               Map.Entry fieldEntry = (Map.Entry)var5.next();
               mapData.put((String)fieldEntry.getKey(), cloneField(fieldEntry.getValue()));
            }
         }

         return "LIST_MAP".equals(fieldTypeName) ? Field.createListMap(mapData) : Field.create(mapData);
      }
   }
}
