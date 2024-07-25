package com.streamsets.pipeline.stage.webclient.common.security;

import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.description.WebClientConnectionConfigurationBean;
import com.streamsets.pipeline.stage.webclient.common.domain.OAuth2GrantTypeValues;
import java.util.List;

public class WebClientOAuth2Credentials implements WebClientCredentials {
   private final OAuth2GrantTypeValues grantType;
   private final String tokenEndpoint;
   private String clientId;
   private String clientSecret;
   private String signingAlgorithm;
   private String signingKey;
   private String tokenHeaders;
   private String tokenClaims;
   private String ownerUsername;
   private String ownerPassword;
   private String ownerClientId;
   private String ownerClientSecret;
   private final List additionalParameters;

   public WebClientOAuth2Credentials(WebClientRealm realm) {
      WebClientConnectionConfigurationBean connection = realm.getConfiguration().connection();
      this.grantType = connection.grantType;
      this.tokenEndpoint = connection.tokenEndpoint;
      this.additionalParameters = connection.additionalParameters;
      switch (this.grantType) {
         case ClientCredentials:
            this.setClientCredentials(connection);
            break;
         case AccessToken:
            this.setAccessTokenCredentials(connection);
            break;
         case OwnerCredentials:
            this.setOwnerCredentials(connection);
      }

   }

   private void setClientCredentials(WebClientConnectionConfigurationBean connection) {
      this.clientId = connection.clientId.get();
      this.clientSecret = connection.clientSecret.get();
   }

   private void setAccessTokenCredentials(WebClientConnectionConfigurationBean connection) {
      this.signingAlgorithm = connection.signingAlgorithm.name();
      this.signingKey = connection.signingKey.get();
      this.tokenHeaders = connection.tokenHeaders;
      this.tokenClaims = connection.tokenClaims;
   }

   private void setOwnerCredentials(WebClientConnectionConfigurationBean connection) {
      this.ownerUsername = connection.ownerUser.get();
      this.ownerPassword = connection.ownerPassword.get();
      this.ownerClientId = connection.ownerClientId.get();
      this.ownerClientSecret = connection.ownerClientSecret.get();
   }

   public WebClientCredentials.Type getType() {
      return WebClientCredentials.Type.OAUTH2;
   }

   public WebClientOAuth2Credentials asWebClientOAuth2Credentials() {
      return this;
   }

   public OAuth2GrantTypeValues getGrantType() {
      return this.grantType;
   }

   public String getTokenEndpoint() {
      return this.tokenEndpoint;
   }

   public String getClientId() {
      return this.clientId;
   }

   public String getClientSecret() {
      return this.clientSecret;
   }

   public String getSigningAlgorithm() {
      return this.signingAlgorithm;
   }

   public String getSigningKey() {
      return this.signingKey;
   }

   public String getTokenHeaders() {
      return this.tokenHeaders;
   }

   public String getTokenClaims() {
      return this.tokenClaims;
   }

   public String getOwnerUsername() {
      return this.ownerUsername;
   }

   public String getOwnerPassword() {
      return this.ownerPassword;
   }

   public String getOwnerClientId() {
      return this.ownerClientId;
   }

   public String getOwnerClientSecret() {
      return this.ownerClientSecret;
   }

   public List getAdditionalParameters() {
      return this.additionalParameters;
   }
}
