package com.streamsets.pipeline.stage.conf.datawarehouse;

import com.streamsets.pipeline.api.Label;

public enum PartitionBoundary implements Label {
   UPPER("Upper Boundary"),
   LOWER("Lower Boundary"),
   OTHER("Expression");

   private final String label;

   private PartitionBoundary(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   public static PartitionBoundary get(String name) {
      PartitionBoundary[] var1 = values();
      int var2 = var1.length;

      for(int var3 = 0; var3 < var2; ++var3) {
         PartitionBoundary pb = var1[var3];
         if (pb.name().equalsIgnoreCase(name)) {
            return pb;
         }
      }

      return null;
   }

   // $FF: synthetic method
   private static PartitionBoundary[] $values() {
      return new PartitionBoundary[]{UPPER, LOWER, OTHER};
   }
}
