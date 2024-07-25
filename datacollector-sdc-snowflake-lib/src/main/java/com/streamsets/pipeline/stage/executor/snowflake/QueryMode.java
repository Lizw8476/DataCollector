package com.streamsets.pipeline.stage.executor.snowflake;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum QueryMode implements Label {
   CONSECUTIVE("Submits a query and waits for completion before submitting another"),
   PARALLEL("Submits all queries at once");

   private String label;

   private QueryMode(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static QueryMode[] $values() {
      return new QueryMode[]{CONSECUTIVE, PARALLEL};
   }
}
