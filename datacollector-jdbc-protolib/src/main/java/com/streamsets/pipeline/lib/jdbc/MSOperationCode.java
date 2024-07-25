package com.streamsets.pipeline.lib.jdbc;

import com.google.common.collect.ImmutableMap;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Map;

public class MSOperationCode {
   static final int DELETE = 1;
   static final int INSERT = 2;
   static final int BEFORE_UPDATE = 3;
   static final int AFTER_UPDATE = 4;
   static final String CT_DELETE = "D";
   static final String CT_INSERT = "I";
   static final String CT_UPDATE = "U";
   static final String OP_FIELD = "__$operation";
   static final ImmutableMap CRUD_MAP = ImmutableMap.builder().put(1, 2).put(2, 1).put(3, 5).put(4, 3).build();
   static final ImmutableMap CT_CRUD_MAP = ImmutableMap.builder().put("D", 2).put("I", 1).put("U", 3).build();

   static String getOpField() {
      return "/__$operation";
   }

   public static void addOperationCodeToRecordHeader(Record record) {
      Map map = record.get().getValueAsListMap();
      if (map.containsKey("__$operation")) {
         int op = (Integer)CRUD_MAP.get(((Field)map.get("__$operation")).getValueAsInteger());
         record.getHeader().setAttribute("sdc.operation.type", String.valueOf(op));
      }

   }

   public static int convertToJDBCCode(String op) {
      if (CT_CRUD_MAP.containsKey(op)) {
         return (Integer)CT_CRUD_MAP.get(op);
      } else {
         throw new UnsupportedOperationException(Utils.format("Operation code {} is not supported", new Object[]{op}));
      }
   }

   public static int convertToJDBCCode(int op) {
      if (CRUD_MAP.containsKey(op)) {
         return (Integer)CRUD_MAP.get(op);
      } else {
         throw new UnsupportedOperationException(Utils.format("Operation code {} is not supported", new Object[]{op}));
      }
   }
}
