package com.streamsets.pipeline.stage.webclient.common.condition.security.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;
import com.streamsets.pipeline.stage.webclient.common.description.WebClientParameterConfigurationBean;
import com.streamsets.pipeline.stage.webclient.common.security.WebClientOAuth2Credentials;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import okhttp3.FormBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class OkHttpOAuth2ServiceImpl implements OkHttpOAuth2Service {
   private WebClientOAuth2Credentials webClientOAuth2Credentials;
   private FormBody.Builder requestBuilder;
   private static final String GRANT_TYPE = "grant_type";
   private static final String CLIENT_CREDENTIALS = "client_credentials";
   private static final String JWT_BEARER = "urn:ietf:params:oauth:grant-type:jwt-bearer";
   private static final String PASSWORD = "password";
   private static final String CLIENT_ID = "client_id";
   private static final String CLIENT_SECRET = "client_secret";
   private static final String OWNER_USERNAME = "username";
   private static final String OWNER_PASSWORD = "password";
   private static final String ASSERTION = "assertion";
   private static final String ACCESS_TOKEN_RFC = "access_token";
   private static final String ACCESS_TOKEN_SF = "accessToken";
   private static final String ACCESS_TOKEN_GOOGLE = "id_token";
   private static final String RSA = "RSA";
   private static final String EC = "EC";
   private static final String BEGIN_PRIVATE_KEY = "-----BEGIN PRIVATE KEY-----";
   private static final String END_PRIVATE_KEY = "-----END PRIVATE KEY-----";
   private static final String BEGIN_RSA_PRIVATE_KEY = "-----BEGIN RSA PRIVATE KEY-----";
   private static final String END_RSA_PRIVATE_KEY = "-----END RSA PRIVATE KEY-----";
   private static final String BEGIN_EC_PRIVATE_KEY = "-----BEGIN EC PRIVATE KEY-----";
   private static final String END_EC_PRIVATE_KEY = "-----END EC PRIVATE KEY-----";
   private static final String SPACE = " ";
   private static final String NEWLINE = "\n";
   private static final String CARRIAGE_RETURN = "\r";

   public OkHttpOAuth2ServiceImpl(WebClientOAuth2Credentials webClientOAuth2Credentials) {
      this.webClientOAuth2Credentials = webClientOAuth2Credentials;
      this.requestBuilder = new FormBody.Builder();
   }

   public String getAccessToken() {
      String accessToken = null;

      try {
         Request request = this.buildOAuth2Request();
         Map response = this.executeOAuth2Request(request);
         accessToken = this.parseAccessToken(response);
         if (accessToken != null && !accessToken.isEmpty()) {
            return accessToken;
         } else {
            throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0061, new Object[0]);
         }
      } catch (JsonProcessingException var4) {
         throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0056, new Object[]{var4.getMessage()});
      } catch (IOException var5) {
         throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0057, new Object[]{var5.getMessage()});
      }
   }

   private void setOAuth2Config() throws JsonProcessingException {
      switch (this.webClientOAuth2Credentials.getGrantType()) {
         case ClientCredentials:
            this.setClientCredentials();
            break;
         case AccessToken:
            this.setJsonWebTokens(this.getJwtToken());
            break;
         case OwnerCredentials:
            this.setOwnerCredentials();
            break;
         default:
            throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0060, new Object[]{this.webClientOAuth2Credentials.getGrantType()});
      }

      this.setAdditionalParameters();
   }

   private void setClientCredentials() {
      this.requestBuilder.add("grant_type", "client_credentials").add("client_id", this.webClientOAuth2Credentials.getClientId()).add("client_secret", this.webClientOAuth2Credentials.getClientSecret());
   }

   private void setJsonWebTokens(String jwtToken) {
      this.requestBuilder.add("grant_type", "urn:ietf:params:oauth:grant-type:jwt-bearer").add("assertion", jwtToken);
   }

   private void setOwnerCredentials() {
      this.requestBuilder.add("grant_type", "password").add("client_id", this.webClientOAuth2Credentials.getOwnerClientId()).add("client_secret", this.webClientOAuth2Credentials.getOwnerClientSecret()).add("username", this.webClientOAuth2Credentials.getOwnerUsername()).add("password", this.webClientOAuth2Credentials.getOwnerPassword());
   }

   private void setAdditionalParameters() {
      List additionalParameters = this.webClientOAuth2Credentials.getAdditionalParameters();
      if (additionalParameters != null) {
         Iterator var2 = additionalParameters.iterator();

         while(var2.hasNext()) {
            WebClientParameterConfigurationBean additionalParameter = (WebClientParameterConfigurationBean)var2.next();
            this.requestBuilder.add(additionalParameter.additionalParameterName, additionalParameter.additionalParameterValue.get());
         }
      }

   }

   private String getJwtToken() throws JsonProcessingException {
      Map tokenHeaders = this.parseJson(this.webClientOAuth2Credentials.getTokenHeaders());
      Map tokenClaims = this.parseJson(this.webClientOAuth2Credentials.getTokenClaims());
      JwtBuilder jwtBuilder = Jwts.builder().setClaims(tokenClaims);
      if (tokenHeaders != null) {
         Iterator var4 = tokenHeaders.entrySet().iterator();

         while(var4.hasNext()) {
            Map.Entry tokenHeader = (Map.Entry)var4.next();
            jwtBuilder.setHeaderParam((String)tokenHeader.getKey(), tokenHeader.getValue());
         }
      }

      if (this.isHMAC()) {
         jwtBuilder.signWith(SignatureAlgorithm.forName(this.webClientOAuth2Credentials.getSigningAlgorithm()), this.webClientOAuth2Credentials.getSigningKey().getBytes(StandardCharsets.UTF_8));
      } else if (this.isRSA()) {
         jwtBuilder.signWith(SignatureAlgorithm.forName(this.webClientOAuth2Credentials.getSigningAlgorithm()), this.parseRSAKey(this.webClientOAuth2Credentials.getSigningKey()));
      } else if (this.isECDSA()) {
         jwtBuilder.signWith(SignatureAlgorithm.forName(this.webClientOAuth2Credentials.getSigningAlgorithm()), this.parseECKey(this.webClientOAuth2Credentials.getSigningKey()));
      }

      return jwtBuilder.compact();
   }

   private Map parseJson(String json) throws JsonProcessingException {
      ObjectMapper objectMapper = new ObjectMapper();
      return (Map)objectMapper.readValue(json, Map.class);
   }

   private Request buildOAuth2Request() throws JsonProcessingException {
      this.setOAuth2Config();
      RequestBody requestBody = this.requestBuilder.build();
      Request request = (new Request.Builder()).url(this.webClientOAuth2Credentials.getTokenEndpoint()).post(requestBody).build();
      return request;
   }

   private Map executeOAuth2Request(Request request) throws IOException {
      OkHttpClient client = new OkHttpClient();
      Response response = client.newCall(request).execute();

      Map var5;
      try {
         if (!response.isSuccessful()) {
            throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0058, new Object[]{response.code(), response.message(), response.body().string()});
         }

         Map responseMap = this.parseJson(response.body().string());
         var5 = responseMap;
      } catch (Throwable var7) {
         if (response != null) {
            try {
               response.close();
            } catch (Throwable var6) {
               var7.addSuppressed(var6);
            }
         }

         throw var7;
      }

      if (response != null) {
         response.close();
      }

      return var5;
   }

   String parseAccessToken(Map response) {
      String accessToken = "";
      if (response.containsKey("access_token")) {
         accessToken = response.get("access_token").toString();
      } else if (response.containsKey("accessToken")) {
         accessToken = response.get("accessToken").toString();
      } else if (response.containsKey("id_token")) {
         accessToken = response.get("id_token").toString();
      }

      return accessToken;
   }

   private boolean isRSA() {
      return SignatureAlgorithm.forName(this.webClientOAuth2Credentials.getSigningAlgorithm()).isRsa();
   }

   private boolean isECDSA() {
      return SignatureAlgorithm.forName(this.webClientOAuth2Credentials.getSigningAlgorithm()).isEllipticCurve();
   }

   private boolean isHMAC() {
      return SignatureAlgorithm.forName(this.webClientOAuth2Credentials.getSigningAlgorithm()).isHmac();
   }

   private PrivateKey parseRSAKey(String key) {
      String privKeyPEM = key.replace("-----BEGIN PRIVATE KEY-----", "").replace("-----END PRIVATE KEY-----", "").replace("-----BEGIN RSA PRIVATE KEY-----", "").replace("-----END RSA PRIVATE KEY-----", "").replace(" ", "").replace("\n", "").replace("\r", "");
      PKCS8EncodedKeySpec keySpec = this.getKeySpec(privKeyPEM);
      KeyFactory kf = null;

      try {
         kf = KeyFactory.getInstance("RSA");
         return kf.generatePrivate(keySpec);
      } catch (NoSuchAlgorithmException var6) {
         throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0059, new Object[]{var6.getMessage()});
      } catch (InvalidKeySpecException var7) {
         throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0055, new Object[]{var7.getMessage()});
      }
   }

   private PrivateKey parseECKey(String key) {
      String privKeyPEM = key.replace("-----BEGIN PRIVATE KEY-----", "").replace("-----END PRIVATE KEY-----", "").replace("-----BEGIN EC PRIVATE KEY-----", "").replace("-----END EC PRIVATE KEY-----", "").replace(" ", "").replace("\n", "").replace("\r", "");
      PKCS8EncodedKeySpec keySpec = this.getKeySpec(privKeyPEM);
      KeyFactory kf = null;

      try {
         kf = KeyFactory.getInstance("EC");
         return kf.generatePrivate(keySpec);
      } catch (NoSuchAlgorithmException var6) {
         throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0059, new Object[]{var6.getMessage()});
      } catch (InvalidKeySpecException var7) {
         throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0055, new Object[]{var7.getMessage()});
      }
   }

   private PKCS8EncodedKeySpec getKeySpec(String privKeyPEM) {
      byte[] encoded = Base64.getDecoder().decode(privKeyPEM.getBytes());
      PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(encoded);
      return keySpec;
   }
}
