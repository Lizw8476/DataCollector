package com.streamsets.datacollector.credential.thycotic.api;

import com.google.api.client.repackaged.com.google.common.base.Joiner;
import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.impl.Utils;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.util.EntityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GetThycoticSecrets {
   private static final Logger LOG = LoggerFactory.getLogger(GetThycoticSecrets.class);

   public String getSecretField(CloseableHttpClient httpclient, String token, String secretServerUrl, Integer secretId, String secretField, String group) {
      secretServerUrl = Joiner.on("").join(secretServerUrl, "/api/v1/secrets/", new Object[]{secretId, "/fields/", secretField});
      LOG.debug("Thycotic Secret Server URL: ", secretServerUrl);

      try {
         String returnedSecret = this.getValue(httpclient, secretServerUrl, token);
         if (returnedSecret != null && !returnedSecret.isEmpty()) {
            returnedSecret = returnedSecret.replace("\"", "");
            return returnedSecret;
         }
      } catch (Exception var9) {
         LOG.debug("Exception in retrieving the secret value: ", var9);
      }

      return null;
   }

   @VisibleForTesting
   protected String getValue(CloseableHttpClient httpclient, String secretServerUrl, String token) throws Exception {
      HttpGet httpGet = new HttpGet(secretServerUrl);
      httpGet.setHeader("Authorization", "Bearer " + token);
      CloseableHttpResponse response2 = httpclient.execute(httpGet);

      String var7;
      try {
         String secretValue = EntityUtils.toString(response2.getEntity(), "UTF-8");
         if (response2.getStatusLine().getStatusCode() != 200) {
            throw new Exception(Utils.format("Error retrieving secret: {}", new Object[]{secretValue}));
         }

         var7 = secretValue;
      } finally {
         response2.close();
      }

      return var7;
   }
}
