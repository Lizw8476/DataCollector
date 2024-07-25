package com.streamsets.pipeline.api.lineage;

import com.streamsets.pipeline.api.Label;

public enum LineageLogicalEndPointTypes implements Label {
   DATABASE("Database"),
   TABLE("Table"),
   FILE("File"),
   OTHER("Other");

   private String label;

   private LineageLogicalEndPointTypes(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static LineageLogicalEndPointTypes[] $values() {
      return new LineageLogicalEndPointTypes[]{DATABASE, TABLE, FILE, OTHER};
   }
}
