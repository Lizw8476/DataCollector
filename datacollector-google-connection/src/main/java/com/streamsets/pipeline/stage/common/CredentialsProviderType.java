package com.streamsets.pipeline.stage.common;

import com.streamsets.pipeline.api.Label;

public enum CredentialsProviderType implements Label {
   DEFAULT_PROVIDER("Default Credentials Provider"),
   JSON_PROVIDER("Service Account Credentials File (JSON)"),
   JSON("Service Account Credentials (JSON)");

   private final String label;

   private CredentialsProviderType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static CredentialsProviderType[] $values() {
      return new CredentialsProviderType[]{DEFAULT_PROVIDER, JSON_PROVIDER, JSON};
   }
}
