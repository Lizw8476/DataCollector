package com.streamsets.pipeline.stage.webclient.common.security;

import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.description.WebClientConnectionConfigurationBean;

public class WebClientOAuth1Credentials implements WebClientCredentials {
   private final String consumerKey;
   private final String consumerSecret;
   private final String accessToken;
   private final String accessSecret;

   public WebClientOAuth1Credentials(WebClientRealm realm) {
      WebClientConnectionConfigurationBean connection = realm.getConfiguration().connection();
      this.consumerKey = connection.consumerKey().get();
      this.consumerSecret = connection.consumerSecret().get();
      this.accessToken = connection.accessToken().get();
      this.accessSecret = connection.accessSecret().get();
   }

   public WebClientCredentials.Type getType() {
      return WebClientCredentials.Type.OAUTH1;
   }

   public WebClientOAuth1Credentials asWebClientOAuth1Credentials() {
      return this;
   }

   public String getConsumerKey() {
      return this.consumerKey;
   }

   public String getConsumerSecret() {
      return this.consumerSecret;
   }

   public String getAccessToken() {
      return this.accessToken;
   }

   public String getAccessSecret() {
      return this.accessSecret;
   }
}
