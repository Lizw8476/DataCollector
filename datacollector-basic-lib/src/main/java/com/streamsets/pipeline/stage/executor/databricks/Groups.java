package com.streamsets.pipeline.stage.executor.databricks;

import com.streamsets.pipeline.api.Label;

public enum Groups implements Label {
   APPLICATION("Job"),
   CREDENTIALS("Credentials"),
   PROXY("Proxy"),
   TLS("TLS");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{APPLICATION, CREDENTIALS, PROXY, TLS};
   }
}
