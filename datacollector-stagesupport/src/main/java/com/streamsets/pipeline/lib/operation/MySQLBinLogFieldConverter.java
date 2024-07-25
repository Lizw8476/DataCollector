package com.streamsets.pipeline.lib.operation;

public class MySQLBinLogFieldConverter implements FieldPathConverter {
   private static final String DATA_FIELD = "Data";
   private static final String OLDDATA_FIELD = "OldData";

   public String getFieldPath(String fieldPath, int operation) {
      return operation == 2 ? fieldPath.replace("Data", "OldData") : fieldPath;
   }
}
