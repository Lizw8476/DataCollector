package com.streamsets.datacollector.credential.azure.keyvault;

import com.google.common.annotations.VisibleForTesting;
import com.microsoft.aad.adal4j.AuthenticationCallback;
import com.microsoft.aad.adal4j.AuthenticationContext;
import com.microsoft.aad.adal4j.AuthenticationResult;
import com.microsoft.aad.adal4j.ClientCredential;
import com.microsoft.azure.keyvault.authentication.KeyVaultCredentials;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class AzureKeyVaultClient extends KeyVaultCredentials {
   private String clientId;
   private String clientKey;
   private AuthenticationResult token;

   AzureKeyVaultClient(String clientId, String clientKey) {
      this.clientId = clientId;
      this.clientKey = clientKey;
   }

   public String doAuthenticate(String authorization, String resource, String scope) {
      if (this.token == null || this.token.getExpiresOnDate().getTime() < this.now() - 60000L) {
         this.token = this.getAccessTokenFromClientCredentials(authorization, resource, this.clientId, this.clientKey);
      }

      return this.token.getAccessToken();
   }

   @VisibleForTesting
   AuthenticationResult getAccessTokenFromClientCredentials(String authorization, String resource, String clientId, String clientKey) {
      ExecutorService service = null;

      AuthenticationResult result;
      try {
         service = Executors.newFixedThreadPool(1);
         AuthenticationContext context = new AuthenticationContext(authorization, false, service);
         ClientCredential credentials = new ClientCredential(clientId, clientKey);
         Future future = context.acquireToken(resource, credentials, null);
         result = (AuthenticationResult)future.get();
      } catch (Exception var13) {
         throw new RuntimeException(var13);
      } finally {
         if (service != null) {
            service.shutdown();
         }

      }

      if (result == null) {
         throw new RuntimeException("authentication result was null");
      } else {
         return result;
      }
   }

   @VisibleForTesting
   long now() {
      return System.currentTimeMillis();
   }
}
