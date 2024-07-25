package com.streamsets.pipeline.stage.web.service.adapter.authenticator;

import com.streamsets.pipeline.stage.webclient.common.security.WebClientBasicCredentials;
import java.util.Map;
import okhttp3.Authenticator;
import okhttp3.Credentials;

public class OkHttpBasicAuthenticatorCreator implements OkHttpAuthenticatorCreator {
   private static final String HEADER_AUTHORIZATION_KEY = "Authorization";
   private final WebClientBasicCredentials credentials;

   public OkHttpBasicAuthenticatorCreator(WebClientBasicCredentials credentials) {
      this.credentials = credentials;
   }

   public Authenticator create() {
      return new BaseAuthenticator() {
         public Map.Entry buildHeader() {
            return Map.entry("Authorization", Credentials.basic(OkHttpBasicAuthenticatorCreator.this.credentials.getUsername(), OkHttpBasicAuthenticatorCreator.this.credentials.getPassword()));
         }
      };
   }
}
