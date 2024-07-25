package com.streamsets.pipeline.stage.bigquery.enterprise.executor;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum QueryMode implements Label {
   SEQUENTIAL("Sequential"),
   PARALLEL("Parallel");

   private String label;

   private QueryMode(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static QueryMode[] $values() {
      return new QueryMode[]{SEQUENTIAL, PARALLEL};
   }
}
