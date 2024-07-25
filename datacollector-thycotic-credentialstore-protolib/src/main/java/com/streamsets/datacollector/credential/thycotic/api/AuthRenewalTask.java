package com.streamsets.datacollector.credential.thycotic.api;

import com.google.common.annotations.VisibleForTesting;
import java.util.ArrayList;
import java.util.List;
import org.apache.http.client.entity.UrlEncodedFormEntity;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.message.BasicNameValuePair;
import org.apache.http.util.EntityUtils;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AuthRenewalTask {
   private static final Logger LOG = LoggerFactory.getLogger(AuthRenewalTask.class);
   private static final String GRANT_TYPE = "password";
   private volatile String accessToken;
   private volatile long expires;
   private String secretServerUrl;
   private String username;
   private String password;
   private CloseableHttpClient httpclient;

   public AuthRenewalTask() {
   }

   public AuthRenewalTask(CloseableHttpClient httpclient, String secretServerUrl, String username, String password) {
      this.secretServerUrl = secretServerUrl;
      this.username = username;
      this.password = password;
      this.httpclient = httpclient;
   }

   public String getAccessToken() {
      if (System.currentTimeMillis() > this.getExpireTime()) {
         try {
            synchronized(this) {
               if (System.currentTimeMillis() > this.getExpireTime()) {
                  this.accessToken = this.fetchAccessToken();
                  if (this.accessToken != null && !this.accessToken.isEmpty()) {
                     this.expires += System.currentTimeMillis();
                  }
               }
            }
         } catch (Exception var4) {
            LOG.debug("Error in fetching the access token: ", var4);
         }
      }

      return this.accessToken;
   }

   @VisibleForTesting
   public String fetchAccessToken() throws Exception {
      HttpPost httpPost = new HttpPost(this.secretServerUrl + "/oauth2/token");
      List nvps = new ArrayList();
      nvps.add(new BasicNameValuePair("username", this.username));
      nvps.add(new BasicNameValuePair("password", this.password));
      nvps.add(new BasicNameValuePair("grant_type", "password"));
      httpPost.setEntity(new UrlEncodedFormEntity(nvps));
      CloseableHttpResponse response2 = this.httpclient.execute(httpPost);

      String var8;
      try {
         String json = EntityUtils.toString(response2.getEntity(), "UTF-8");
         JSONParser parser = new JSONParser();
         Object resultObject = parser.parse(json);
         if (!(resultObject instanceof JSONObject)) {
            return null;
         }

         JSONObject obj = (JSONObject)resultObject;
         if (obj.get("error") != null) {
            throw new Exception("Error authenticating. Ensure username / password are correct and web services are enabled");
         }

         this.accessToken = (String)obj.get("access_token");
         this.expires = (Long)obj.get("expires_in");
         LOG.debug("Auth Bearer Token {}:", this.accessToken);
         var8 = this.accessToken;
      } finally {
         response2.close();
      }

      return var8;
   }

   @VisibleForTesting
   public long getExpireTime() {
      return this.expires;
   }
}
