package com.streamsets.pipeline.stage.bigquery.enterprise.executor;

import com.streamsets.pipeline.api.Label;

public enum Groups implements Label {
   BIGQUERY_CONNECTION("Connection"),
   QUERIES("Queries");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{BIGQUERY_CONNECTION, QUERIES};
   }
}
