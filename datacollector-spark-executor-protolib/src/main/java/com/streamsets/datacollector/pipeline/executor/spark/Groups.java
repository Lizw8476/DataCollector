package com.streamsets.datacollector.pipeline.executor.spark;

import com.streamsets.pipeline.api.Label;

public enum Groups implements Label {
   SPARK("Spark"),
   APPLICATION("Application"),
   CREDENTIALS("Credentials");

   private String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{SPARK, APPLICATION, CREDENTIALS};
   }
}
