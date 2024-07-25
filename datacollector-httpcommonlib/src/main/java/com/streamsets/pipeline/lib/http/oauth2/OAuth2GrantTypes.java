package com.streamsets.pipeline.lib.http.oauth2;

import com.streamsets.pipeline.api.Label;

public enum OAuth2GrantTypes implements Label {
   CLIENT_CREDENTIALS("Client Credentials Grant"),
   RESOURCE_OWNER("Resource Owner Password Credentials Grant"),
   JWT("JSON Web Tokens");

   private String label;

   private OAuth2GrantTypes(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static OAuth2GrantTypes[] $values() {
      return new OAuth2GrantTypes[]{CLIENT_CREDENTIALS, RESOURCE_OWNER, JWT};
   }
}
