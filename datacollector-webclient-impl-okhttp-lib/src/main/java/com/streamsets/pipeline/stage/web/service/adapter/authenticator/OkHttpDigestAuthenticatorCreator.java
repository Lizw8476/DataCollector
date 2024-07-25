package com.streamsets.pipeline.stage.web.service.adapter.authenticator;

import com.burgstaller.okhttp.digest.Credentials;
import com.burgstaller.okhttp.digest.DigestAuthenticator;
import com.streamsets.pipeline.stage.webclient.common.security.WebClientDigestCredentials;
import okhttp3.Authenticator;

public class OkHttpDigestAuthenticatorCreator implements OkHttpAuthenticatorCreator {
   private final WebClientDigestCredentials credentials;

   public OkHttpDigestAuthenticatorCreator(WebClientDigestCredentials credentials) {
      this.credentials = credentials;
   }

   public Authenticator create() {
      return new DigestAuthenticator(new Credentials(this.credentials.getUsername(), this.credentials.getPassword()));
   }
}
