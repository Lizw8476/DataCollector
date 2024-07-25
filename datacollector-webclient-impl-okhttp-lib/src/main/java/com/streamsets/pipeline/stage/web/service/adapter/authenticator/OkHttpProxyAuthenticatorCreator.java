package com.streamsets.pipeline.stage.web.service.adapter.authenticator;

import com.streamsets.pipeline.stage.webclient.common.security.WebClientProxyCredentials;

public class OkHttpProxyAuthenticatorCreator extends OkHttpBasicAuthenticatorCreator {
   public OkHttpProxyAuthenticatorCreator(WebClientProxyCredentials credentials) {
      super(credentials);
   }
}
