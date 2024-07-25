package com.streamsets.datacollector.pipeline.executor.spark.yarn;

import com.streamsets.pipeline.api.Label;

public enum Language implements Label {
   JVM("Scala/Java"),
   PYTHON("Python");

   private String label;

   private Language(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Language[] $values() {
      return new Language[]{JVM, PYTHON};
   }
}
