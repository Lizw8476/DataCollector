package com.streamsets.pipeline.lib.operation;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class OperationType {
   public static final String SDC_OPERATION_TYPE = "sdc.operation.type";
   public static final int INSERT_CODE = 1;
   public static final int DELETE_CODE = 2;
   public static final int UPDATE_CODE = 3;
   public static final int UPSERT_CODE = 4;
   public static final int UNSUPPORTED_CODE = 5;
   public static final int UNDELETE_CODE = 6;
   public static final int REPLACE_CODE = 7;
   public static final int MERGE_CODE = 8;
   public static final int LOAD_CODE = 9;
   private static final Map CODE_LABEL;
   private static final Map LABEL_CODE;
   private static final Map OPERATION_METADATA;

   public static String getLabelFromIntCode(int code) {
      return (String)CODE_LABEL.getOrDefault(code, "UNSUPPORTED");
   }

   public static String getOperationMetadataFromOPCode(int code) {
      return (String)OPERATION_METADATA.getOrDefault(code, "unsupported");
   }

   public static String getLabelFromStringCode(String code) throws NumberFormatException {
      try {
         int intCode = Integer.parseInt(code);
         return getLabelFromIntCode(intCode);
      } catch (NumberFormatException var2) {
         throw new NumberFormatException(String.format("%s but received '%s'", "operation code must be numeric", code));
      }
   }

   public static int getCodeFromLabel(String op) {
      return (Integer)LABEL_CODE.getOrDefault(op, -1);
   }

   static {
      Map map = new HashMap();
      map.put(1, "INSERT");
      map.put(2, "DELETE");
      map.put(3, "UPDATE");
      map.put(4, "UPSERT");
      map.put(5, "UNSUPPORTED");
      map.put(6, "UNDELETE");
      map.put(7, "REPLACE");
      map.put(8, "MERGE");
      map.put(9, "LOAD");
      CODE_LABEL = Collections.unmodifiableMap(map);
      map = new HashMap();
      map.put("INSERT", 1);
      map.put("DELETE", 2);
      map.put("UPDATE", 3);
      map.put("UPSERT", 4);
      map.put("UNSUPPORTED", 5);
      map.put("UNDELETE", 6);
      map.put("REPLACE", 7);
      map.put("MERGE", 8);
      map.put("LOAD", 9);
      LABEL_CODE = Collections.unmodifiableMap(map);
      map = new HashMap();
      map.put(4, "index");
      map.put(1, "create");
      map.put(3, "update");
      map.put(8, "update");
      map.put(2, "delete");
      OPERATION_METADATA = Collections.unmodifiableMap(map);
   }
}
