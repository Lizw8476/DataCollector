package com.streamsets.pipeline.stage.executor.databricks;

import com.streamsets.pipeline.api.Label;

public enum CredentialType implements Label {
   PASSWORD("Username/Password"),
   TOKEN("Token");

   private final String label;

   private CredentialType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static CredentialType[] $values() {
      return new CredentialType[]{PASSWORD, TOKEN};
   }
}
