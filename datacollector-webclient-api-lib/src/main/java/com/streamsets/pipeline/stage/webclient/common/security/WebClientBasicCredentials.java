package com.streamsets.pipeline.stage.webclient.common.security;

import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;

public class WebClientBasicCredentials implements WebClientCredentials {
   private final String username;
   private final String password;

   public WebClientBasicCredentials(WebClientRealm realm) {
      this.username = realm.getConfiguration().connection().user().get();
      this.password = realm.getConfiguration().connection().password().get();
   }

   public WebClientCredentials.Type getType() {
      return WebClientCredentials.Type.BASIC;
   }

   public WebClientBasicCredentials asWebClientBasicCredentials() {
      return this;
   }

   public String getUsername() {
      return this.username;
   }

   public String getPassword() {
      return this.password;
   }
}
