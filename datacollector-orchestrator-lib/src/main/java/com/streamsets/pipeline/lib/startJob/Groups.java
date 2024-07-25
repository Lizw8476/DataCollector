package com.streamsets.pipeline.lib.startJob;

import com.streamsets.pipeline.api.Label;

public enum Groups implements Label {
   JOB("Job"),
   CREDENTIALS("Credentials"),
   HTTP("HTTP"),
   PROXY("Proxy"),
   TLS("TLS"),
   LOGGING("Logging");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{JOB, CREDENTIALS, HTTP, PROXY, TLS, LOGGING};
   }
}
