package com.streamsets.pipeline.stage.executor;

import com.streamsets.pipeline.api.Label;

public enum DatabricksGroups implements Label {
   STORAGE("Storage");

   private final String label;

   private DatabricksGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static DatabricksGroups[] $values() {
      return new DatabricksGroups[]{STORAGE};
   }
}
