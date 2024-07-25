package com.streamsets.pipeline.lib.connection.snowflake.utils;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.connection.Errors;
import com.streamsets.pipeline.lib.connection.snowflake.SnowflakeConnection;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.io.UnsupportedEncodingException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Scanner;
import org.apache.commons.lang3.StringUtils;
import org.json.JSONException;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SnowflakeOAuthProvider {
   private static final Logger LOG = LoggerFactory.getLogger(SnowflakeOAuthProvider.class);
   private static final String CODE_GRANT_KEY = "code";
   private static final String CODE_GRANT = "authorization_code";
   private static final String ACCESS_TOKEN = "access_token";
   private static final String REFRESH_TOKEN = "refresh_token";
   private static final String ACCESS_TOKEN_EXPIRATION = "expires_in";
   private static final String REFRESH_TOKEN_EXPIRATION = "refresh_token_expires_in";
   private static final String ERROR_TOKEN = "error";
   private static final String ERROR_MESSAGE = "message";
   private static final String ACCESS_TOKEN_PREFIX = "ver:1";
   private static final String REFRESH_TOKEN_PREFIX = "ver:2";
   private static final String TOKEN_DATA_REQUEST = "grant_type=%s&%s=%s&redirect_uri=%s";
   private final SnowflakeConnection connection;
   private String accessToken;
   private String refreshToken;
   private String codeGrant;
   private long accessTokenExpiration = Long.MAX_VALUE;
   private long refreshTokenExpiration = Long.MAX_VALUE;

   public SnowflakeOAuthProvider(SnowflakeConnection connection) {
      this.connection = connection;
      this.init();
   }

   private void init() {
      String initialToken = this.connection.oauthToken.get();

      try {
         JSONObject token = new JSONObject(initialToken);
         LOG.info("Snowflake OAuth Token in JSON format. Parsing...");
         this.parseJSONToken(token);
         if (this.refreshToken != null) {
            this.accessToken = null;
         }
      } catch (JSONException var3) {
         if (initialToken.startsWith("ver:1")) {
            LOG.info("Snowflake OAuth Access Token in Connection Configuration");
            this.accessToken = initialToken;
         } else if (initialToken.startsWith("ver:2")) {
            LOG.info("Snowflake OAuth Refresh Token in Connection Configuration");
            this.refreshToken = initialToken;
         } else {
            LOG.info("Snowflake OAuth Authorization Code in Connection Configuration");
            this.codeGrant = initialToken;
         }
      }

      if ((!StringUtils.isEmpty(this.refreshToken) || !StringUtils.isEmpty(this.codeGrant)) && (StringUtils.isEmpty(this.connection.oauthClientId.get()) || StringUtils.isEmpty(this.connection.oauthClientSecret.get()))) {
         LOG.error(Errors.SNOWFLAKE_CONNECTION_03.getMessage());
         throw new StageException(Errors.SNOWFLAKE_CONNECTION_03, new Object[0]);
      } else if (!StringUtils.isEmpty(this.codeGrant) && StringUtils.isEmpty(this.connection.oauthRedirectUri.get())) {
         LOG.error(Errors.SNOWFLAKE_CONNECTION_04.getMessage());
         throw new StageException(Errors.SNOWFLAKE_CONNECTION_04, new Object[0]);
      }
   }

   public synchronized String getAccessToken() {
      if (this.accessToken == null || this.isExpired(this.accessTokenExpiration)) {
         this.loadToken();
      }

      return this.accessToken;
   }

   private boolean isExpired(long expiration) {
      return Instant.now().getEpochSecond() >= expiration;
   }

   public void loadToken() {
      LOG.info("Requesting Snowflake OAuth Access Token");

      try {
         String grantData = this.getGrantData();
         URL url = new URL(this.connection.getUrlBuilder().getOAuthRequestUrl());
         HttpURLConnection httpConn = (HttpURLConnection)url.openConnection();
         httpConn.setRequestMethod("POST");
         httpConn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded;charset=UTF-8");
         byte[] message = (this.connection.oauthClientId.get() + ":" + this.connection.oauthClientSecret.get()).getBytes(StandardCharsets.UTF_8);
         String basicAuth = Base64.getEncoder().encodeToString(message);
         httpConn.setRequestProperty("Authorization", "Basic " + basicAuth);
         httpConn.setDoOutput(true);
         OutputStreamWriter writer = new OutputStreamWriter(httpConn.getOutputStream());
         writer.write(grantData);
         writer.flush();
         writer.close();
         httpConn.getOutputStream().close();
         InputStream responseStream = httpConn.getResponseCode() / 100 == 2 ? httpConn.getInputStream() : httpConn.getErrorStream();
         Scanner s = (new Scanner(responseStream)).useDelimiter("\\A");
         String response = s.hasNext() ? s.next() : "";
         JSONObject token = new JSONObject(response);
         if (token.has("error")) {
            throw new StageException(Errors.SNOWFLAKE_CONNECTION_00, new Object[]{token.getString("message"), response});
         } else {
            this.parseJSONToken(token);
            this.parseJSONTokenExpiration(token);
         }
      } catch (Exception var11) {
         LOG.error(Errors.SNOWFLAKE_CONNECTION_01.getMessage(), var11);
         throw new StageException(Errors.SNOWFLAKE_CONNECTION_01, new Object[]{var11});
      }
   }

   private void parseJSONToken(JSONObject token) {
      if (token.has("access_token")) {
         LOG.info("Snowflake OAuth Token Access Token retrieved");
         this.accessToken = token.getString("access_token");
      }

      if (token.has("refresh_token")) {
         LOG.info("Snowflake OAuth Token Refresh Token retrieved");
         this.refreshToken = token.getString("refresh_token");
      }

   }

   private void parseJSONTokenExpiration(JSONObject token) {
      if (token.has("expires_in")) {
         this.accessTokenExpiration = Instant.now().getEpochSecond() + token.getLong("expires_in");
         LOG.info("Snowflake OAuth Access Token expiration time: {}", this.accessTokenExpiration);
      }

      if (token.has("refresh_token_expires_in")) {
         this.refreshTokenExpiration = Instant.now().getEpochSecond() + token.getLong("refresh_token_expires_in");
         LOG.info("Snowflake OAuth Refresh Token expiration time: {}", this.refreshTokenExpiration);
      }

   }

   private String getGrantData() throws UnsupportedEncodingException {
      String grantType;
      String tokenKey;
      String tokenData;
      if (this.refreshToken != null && !this.isExpired(this.refreshTokenExpiration)) {
         grantType = "refresh_token";
         tokenKey = "refresh_token";
         tokenData = this.refreshToken;
      } else {
         if (this.codeGrant == null) {
            LOG.error(Errors.SNOWFLAKE_CONNECTION_02.getMessage());
            throw new StageException(Errors.SNOWFLAKE_CONNECTION_02, new Object[0]);
         }

         grantType = "authorization_code";
         tokenKey = "code";
         tokenData = this.codeGrant;
      }

      tokenData = URLEncoder.encode(tokenData, "UTF-8");
      String grantData = String.format("grant_type=%s&%s=%s&redirect_uri=%s", grantType, tokenKey, tokenData, this.connection.oauthRedirectUri.get());
      LOG.trace("Snowflake OAuth Token Request data: {}", grantData);
      return grantData;
   }
}
