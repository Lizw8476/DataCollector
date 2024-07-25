package com.streamsets.pipeline.stage.webclient.common.security;

import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;

public class WebClientBearerCredentials implements WebClientCredentials {
   private final String token;

   public WebClientBearerCredentials(WebClientRealm realm) {
      this.token = realm.getConfiguration().connection().bearerToken().get();
   }

   public WebClientCredentials.Type getType() {
      return WebClientCredentials.Type.BEARER;
   }

   public WebClientBearerCredentials asWebClientBearerCredentials() {
      return this;
   }

   public String getToken() {
      return this.token;
   }
}
