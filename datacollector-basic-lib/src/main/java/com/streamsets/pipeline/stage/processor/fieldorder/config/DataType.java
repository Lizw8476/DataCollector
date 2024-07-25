package com.streamsets.pipeline.stage.processor.fieldorder.config;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;
import com.streamsets.pipeline.api.Field.Type;

@GenerateResourceBundle
public enum DataType implements Label {
   BOOLEAN("BOOLEAN", Type.BOOLEAN),
   SHORT("SHORT", Type.SHORT),
   INTEGER("INTEGER", Type.INTEGER),
   LONG("LONG", Type.LONG),
   FLOAT("FLOAT", Type.FLOAT),
   DOUBLE("DOUBLE", Type.DOUBLE),
   DATE("DATE", Type.DATE),
   DATETIME("DATETIME", Type.DATETIME),
   TIME("TIME", Type.TIME),
   DECIMAL("DECIMAL", Type.DECIMAL),
   STRING("STRING", Type.STRING);

   private String label;
   private Field.Type type;

   private DataType(String label, Field.Type type) {
      this.label = label;
      this.type = type;
   }

   public String getLabel() {
      return this.label;
   }

   public Field.Type getType() {
      return this.type;
   }

   // $FF: synthetic method
   private static DataType[] $values() {
      return new DataType[]{BOOLEAN, SHORT, INTEGER, LONG, FLOAT, DOUBLE, DATE, DATETIME, TIME, DECIMAL, STRING};
   }
}
