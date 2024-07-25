package com.streamsets.pipeline.stage.executor.databricks;

import com.streamsets.pipeline.api.Label;

public enum JobType implements Label {
   NOTEBOOK("Notebook Job"),
   JAR("Jar Job");

   private final String label;

   private JobType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static JobType[] $values() {
      return new JobType[]{NOTEBOOK, JAR};
   }
}
