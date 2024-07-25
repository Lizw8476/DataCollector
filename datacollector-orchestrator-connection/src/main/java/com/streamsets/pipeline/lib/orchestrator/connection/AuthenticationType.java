package com.streamsets.pipeline.lib.orchestrator.connection;

import com.streamsets.pipeline.api.Label;

public enum AuthenticationType implements Label {
   USER_PASSWORD("User & Password (SCH 3.x only)"),
   API_USER_CREDENTIALS("API User Credentials");

   private final String label;

   private AuthenticationType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static AuthenticationType[] $values() {
      return new AuthenticationType[]{USER_PASSWORD, API_USER_CREDENTIALS};
   }
}
