package com.streamsets.pipeline.stage.webclient.common.security;

import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;

public class WebClientProxyCredentials extends WebClientBasicCredentials {
   public WebClientProxyCredentials(WebClientRealm realm) {
      super(realm);
   }
}
