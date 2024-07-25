package com.streamsets.pipeline.stage.destination.cassandra;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   CASSANDRA("Cassandra"),
   CREDENTIALS("Credentials"),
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
      return new Groups[]{CASSANDRA, CREDENTIALS, TLS};
   }
}
