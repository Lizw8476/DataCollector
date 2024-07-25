package com.streamsets.pipeline.lib.datawarehouse.sql.table;

import com.streamsets.pipeline.api.Label;

public enum RejectType implements Label {
   NONE("None"),
   PERCENTAGE("Percentage"),
   VALUE("Value");

   private final String label;

   private RejectType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static RejectType[] $values() {
      return new RejectType[]{NONE, PERCENTAGE, VALUE};
   }
}
