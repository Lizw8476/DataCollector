package com.streamsets.pipeline.stage.web.service.adapter.authenticator;

import com.streamsets.pipeline.stage.webclient.common.security.WebClientBearerCredentials;
import java.util.Map;
import okhttp3.Authenticator;

public class OkHttpBearerAuthenticatorCreator implements OkHttpAuthenticatorCreator {
   private static final String HEADER_AUTHORIZATION_KEY = "Authorization";
   private static final String HEADER_AUTHORIZATION_VALUE_PREFIX = "Bearer ";
   private final WebClientBearerCredentials credentials;

   public OkHttpBearerAuthenticatorCreator(WebClientBearerCredentials credentials) {
      this.credentials = credentials;
   }

   public Authenticator create() {
      return new BaseAuthenticator() {
         public Map.Entry buildHeader() {
            return Map.entry("Authorization", "Bearer " + OkHttpBearerAuthenticatorCreator.this.credentials.getToken());
         }
      };
   }
}
