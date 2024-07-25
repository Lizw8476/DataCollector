package com.streamsets.pipeline.lib.salesforce;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum DataType implements Label {
   USE_SALESFORCE_TYPE("Use Salesforce field type"),
   BOOLEAN("BOOLEAN"),
   CHAR("CHAR"),
   BYTE("BYTE"),
   SHORT("SHORT"),
   INTEGER("INTEGER"),
   LONG("LONG"),
   FLOAT("FLOAT"),
   DOUBLE("DOUBLE"),
   DECIMAL("DECIMAL"),
   STRING("STRING"),
   BYTE_ARRAY("BYTE_ARRAY"),
   DATETIME("DATETIME");

   private String label;

   private DataType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static DataType[] $values() {
      return new DataType[]{USE_SALESFORCE_TYPE, BOOLEAN, CHAR, BYTE, SHORT, INTEGER, LONG, FLOAT, DOUBLE, DECIMAL, STRING, BYTE_ARRAY, DATETIME};
   }
}
