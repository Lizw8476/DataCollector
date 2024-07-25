package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum DataType implements Label {
   USE_COLUMN_TYPE("Use db column type"),
   BOOLEAN("BOOLEAN"),
   SHORT("SHORT"),
   INTEGER("INTEGER"),
   LONG("LONG"),
   FLOAT("FLOAT"),
   DOUBLE("DOUBLE"),
   DATE("DATE"),
   DATETIME("DATETIME"),
   TIME("TIME"),
   DECIMAL("DECIMAL"),
   STRING("STRING"),
   BYTE_ARRAY("BYTE_ARRAY");

   private String label;

   private DataType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static DataType[] $values() {
      return new DataType[]{USE_COLUMN_TYPE, BOOLEAN, SHORT, INTEGER, LONG, FLOAT, DOUBLE, DATE, DATETIME, TIME, DECIMAL, STRING, BYTE_ARRAY};
   }
}
