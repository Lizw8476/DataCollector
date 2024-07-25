package com.streamsets.datacollector.google.secret.manager.credentialstore;

import com.google.api.gax.core.CredentialsProvider;
import com.google.cloud.secretmanager.v1.AccessSecretVersionResponse;
import com.google.cloud.secretmanager.v1.SecretManagerServiceClient;
import com.google.cloud.secretmanager.v1.SecretManagerServiceSettings;
import com.google.cloud.secretmanager.v1.SecretVersionName;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.credential.CredentialStore;
import com.streamsets.pipeline.api.credential.CredentialValue;
import java.io.IOException;
import java.util.regex.Pattern;

public class GoogleSecretManagerCredentialValue implements CredentialValue {
   final String projectId;
   final String secretId;
   final String secretVersion;
   final String delimiter;
   final CredentialsProvider credentialsProvider;
   private final CredentialStore.Context context;

   GoogleSecretManagerCredentialValue(CredentialStore.Context context, String delimiter, String projectId, String secretIdAndVersion, CredentialsProvider credentialsProvider) {
      this.context = context;
      this.delimiter = delimiter;
      this.projectId = projectId;
      this.credentialsProvider = credentialsProvider;
      if (secretIdAndVersion != null && secretIdAndVersion.split(Pattern.quote(delimiter)).length == 2) {
         this.secretId = this.getSecretId(secretIdAndVersion);
         this.secretVersion = this.getSecretVersion(secretIdAndVersion);
      } else {
         throw new StageException(Errors.GOOGLE_SECRET_MANAGER_03, new Object[]{delimiter, secretIdAndVersion});
      }
   }

   private String getSecretId(String secretIdAndVersion) {
      return secretIdAndVersion.split(Pattern.quote(this.delimiter))[0];
   }

   private String getSecretVersion(String secretIdAndVersion) {
      return secretIdAndVersion.split(Pattern.quote(this.delimiter))[1];
   }

   public String get() throws StageException {
      try {
         SecretManagerServiceClient client = SecretManagerServiceClient.create(((SecretManagerServiceSettings.Builder)SecretManagerServiceSettings.newBuilder().setCredentialsProvider(this.credentialsProvider)).build());

         String var4;
         try {
            SecretVersionName secretVersionName = SecretVersionName.of(this.projectId, this.secretId, this.secretVersion);
            AccessSecretVersionResponse response = client.accessSecretVersion(secretVersionName);
            var4 = response.getPayload().getData().toStringUtf8();
         } catch (Throwable var6) {
            if (client != null) {
               try {
                  client.close();
               } catch (Throwable var5) {
                  var6.addSuppressed(var5);
               }
            }

            throw var6;
         }

         if (client != null) {
            client.close();
         }

         return var4;
      } catch (IOException var7) {
         throw new StageException(Errors.GOOGLE_SECRET_MANAGER_01, new Object[]{this.context.getId(), this.secretId, var7});
      }
   }
}
