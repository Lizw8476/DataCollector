package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector;

import com.streamsets.pipeline.api.Label;

public enum DelverTask implements Label {
   SAMPLE("Sample"),
   QUERY("Query"),
   FETCH("Fetch"),
   MINE("Mine");

   private final String label;

   private DelverTask(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static DelverTask[] $values() {
      return new DelverTask[]{SAMPLE, QUERY, FETCH, MINE};
   }
}
