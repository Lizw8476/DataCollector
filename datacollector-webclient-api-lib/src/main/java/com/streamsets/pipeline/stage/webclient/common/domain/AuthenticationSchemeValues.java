package com.streamsets.pipeline.stage.webclient.common.domain;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum AuthenticationSchemeValues implements Label {
   None("None"),
   Basic("Basic"),
   Digest("Digest"),
   Bearer("Bearer"),
   OAuth1("OAuth 1"),
   OAuth2("OAuth 2");

   private final String label;

   private AuthenticationSchemeValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static AuthenticationSchemeValues[] $values() {
      return new AuthenticationSchemeValues[]{None, Basic, Digest, Bearer, OAuth1, OAuth2};
   }
}
