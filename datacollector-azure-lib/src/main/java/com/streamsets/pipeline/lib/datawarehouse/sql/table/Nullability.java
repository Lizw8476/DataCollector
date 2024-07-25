package com.streamsets.pipeline.lib.datawarehouse.sql.table;

import com.streamsets.pipeline.api.Label;

public enum Nullability implements Label {
   NULL("Null"),
   NOT_NULL("Not Null");

   private String label;

   private Nullability(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   public String getStringForQuery() {
      return this == NOT_NULL ? "NOT NULL" : this.name();
   }

   // $FF: synthetic method
   private static Nullability[] $values() {
      return new Nullability[]{NULL, NOT_NULL};
   }
}
