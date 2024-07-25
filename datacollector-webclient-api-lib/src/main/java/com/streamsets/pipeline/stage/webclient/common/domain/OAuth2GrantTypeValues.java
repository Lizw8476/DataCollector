package com.streamsets.pipeline.stage.webclient.common.domain;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum OAuth2GrantTypeValues implements Label {
   ClientCredentials("Client Credentials"),
   AccessToken("Access Token"),
   OwnerCredentials("Owner Credentials");

   private final String label;

   private OAuth2GrantTypeValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static OAuth2GrantTypeValues[] $values() {
      return new OAuth2GrantTypeValues[]{ClientCredentials, AccessToken, OwnerCredentials};
   }
}
