package com.streamsets.datacollector.creation.udf;

import com.streamsets.pipeline.api.Label;

public enum SQLType implements Label {
   NUMBER,
   FLOAT,
   VARCHAR,
   BINARY,
   BOOLEAN,
   DATE,
   TIME,
   TIMESTAMP_TZ,
   ARRAY,
   OBJECT;

   public String getLabel() {
      return this.name();
   }

   // $FF: synthetic method
   private static SQLType[] $values() {
      return new SQLType[]{NUMBER, FLOAT, VARCHAR, BINARY, BOOLEAN, DATE, TIME, TIMESTAMP_TZ, ARRAY, OBJECT};
   }
}
