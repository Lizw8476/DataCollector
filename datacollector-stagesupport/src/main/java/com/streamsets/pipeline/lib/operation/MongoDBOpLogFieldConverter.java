package com.streamsets.pipeline.lib.operation;

public class MongoDBOpLogFieldConverter implements FieldPathConverter {
   private static final String ID_FIELD = "_id";
   private static final String OP_FIELD = "o";
   private static final String OP2_FIELD = "o2";
   private static final String SET_FIELD = "\\$set";

   public String getFieldPath(String fieldPath, int operation) {
      if (operation == 3) {
         return fieldPath.contains("_id") ? fieldPath.replace("o", "o2") : fieldPath.replaceFirst("o", String.format("%s/%s", "o", "\\$set"));
      } else {
         return fieldPath;
      }
   }
}
