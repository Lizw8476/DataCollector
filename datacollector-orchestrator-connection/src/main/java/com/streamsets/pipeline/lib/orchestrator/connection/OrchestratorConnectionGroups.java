package com.streamsets.pipeline.lib.orchestrator.connection;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum OrchestratorConnectionGroups implements Label {
   JOB("Control Hub"),
   CREDENTIALS("Credentials"),
   HTTP("HTTP"),
   PROXY("Proxy"),
   TLS("TLS");

   private final String label;

   private OrchestratorConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static OrchestratorConnectionGroups[] $values() {
      return new OrchestratorConnectionGroups[]{JOB, CREDENTIALS, HTTP, PROXY, TLS};
   }
}
