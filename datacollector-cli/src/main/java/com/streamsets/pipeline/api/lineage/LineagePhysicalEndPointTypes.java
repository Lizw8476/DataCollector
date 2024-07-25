package com.streamsets.pipeline.api.lineage;

import com.streamsets.pipeline.api.Label;

public enum LineagePhysicalEndPointTypes implements Label {
   JDBC("Jdbc"),
   HDFS("HDFS"),
   HIVE("Hive"),
   OTHER("Other");

   private String label;

   private LineagePhysicalEndPointTypes(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static LineagePhysicalEndPointTypes[] $values() {
      return new LineagePhysicalEndPointTypes[]{JDBC, HDFS, HIVE, OTHER};
   }
}
