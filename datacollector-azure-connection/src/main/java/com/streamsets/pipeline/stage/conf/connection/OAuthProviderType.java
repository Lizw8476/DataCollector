package com.streamsets.pipeline.stage.conf.connection;

import com.streamsets.pipeline.api.Label;

public enum OAuthProviderType implements Label {
   CLIENT("OAuth with Service Principal", "org.apache.hadoop.fs.azurebfs.oauth2.ClientCredsTokenProvider"),
   AMI("Azure Managed Identity", "org.apache.hadoop.fs.azurebfs.oauth2.MsiTokenProvider"),
   SHARED_KEY("Shared Key", "");

   private final String label;
   private final String oAuthTypeClass;

   private OAuthProviderType(String label, String oAuthTypeClass) {
      this.label = label;
      this.oAuthTypeClass = oAuthTypeClass;
   }

   public String getLabel() {
      return this.label;
   }

   public String getOAuthTypeClass() {
      return this.oAuthTypeClass;
   }

   // $FF: synthetic method
   private static OAuthProviderType[] $values() {
      return new OAuthProviderType[]{CLIENT, AMI, SHARED_KEY};
   }
}
