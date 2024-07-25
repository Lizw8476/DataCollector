package com.streamsets.pipeline.stage.webclient.common.security;

import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;

public class WebClientDigestCredentials extends WebClientBasicCredentials {
   public WebClientDigestCredentials(WebClientRealm realm) {
      super(realm);
   }

   public WebClientCredentials.Type getType() {
      return WebClientCredentials.Type.DIGEST;
   }

   public WebClientDigestCredentials asWebClientDigestCredentials() {
      return this;
   }
}
