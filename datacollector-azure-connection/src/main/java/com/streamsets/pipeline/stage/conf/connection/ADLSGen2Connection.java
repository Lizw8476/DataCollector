package com.streamsets.pipeline.stage.conf.connection;

import com.azure.identity.ClientSecretCredential;
import com.azure.identity.ClientSecretCredentialBuilder;
import com.azure.identity.ManagedIdentityCredentialBuilder;
import com.azure.storage.common.StorageSharedKeyCredential;
import com.azure.storage.file.datalake.DataLakeServiceClient;
import com.azure.storage.file.datalake.DataLakeServiceClientBuilder;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;

@LimitedPrivate
@Unstable
@ConnectionDef(
   label = "Azure Data Lake Storage Gen2",
   type = "STREAMSETS_ADLS_GEN2",
   description = "Connects to Azure Data Lake Storage Gen2",
   version = 2,
   upgraderDef = "upgrader/ADLSGen2Connection.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR, ConnectionEngine.TRANSFORMER}
)
@ConfigGroups(AzureConnectionGroups.class)
public class ADLSGen2Connection extends AzureConnection {
   public static final String TYPE = "STREAMSETS_ADLS_GEN2";
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      defaultValue = "example.dfs.core.windows.net",
      label = "Account FQDN",
      description = "Fully qualified domain name of the Data Lake Storage account",
      displayPosition = 1,
      group = "#0"
   )
   public CredentialValue accountFQDN;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Secure Connection",
      description = "Enable a secure connection using abfss protocol",
      displayPosition = 3,
      group = "#0"
   )
   public boolean secureConnection;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "CLIENT",
      label = "Authentication Method",
      description = "Method used to authenticate connections to Azure",
      displayPosition = 4,
      group = "#0"
   )
   @ValueChooserModel(OAuthProviderTypeValues.class)
   public OAuthProviderType authMethod;

   public String getAccountFqdn() {
      return this.accountFQDN.get();
   }

   public DataLakeServiceClient createADLSGen2ServiceClient() {
      DataLakeServiceClientBuilder serviceClientBuilder = (new DataLakeServiceClientBuilder()).endpoint(this.getAzureServiceUrl());
      switch (this.authMethod) {
         case CLIENT:
            ClientSecretCredential clientSecretCredential = ((ClientSecretCredentialBuilder)((ClientSecretCredentialBuilder)((ClientSecretCredentialBuilder)(new ClientSecretCredentialBuilder()).clientId(this.clientId.get())).clientSecret(this.clientKey.get()).tenantId(this.getTenantId())).executorService(new SafeScheduledExecutorService(1, "ClientSecretCredential Runner - "))).build();
            serviceClientBuilder.credential(clientSecretCredential);
            break;
         case AMI:
            serviceClientBuilder.credential((new ManagedIdentityCredentialBuilder()).clientId(this.clientId.get()).build());
            break;
         case SHARED_KEY:
            serviceClientBuilder.credential(new StorageSharedKeyCredential(this.getAccountName(), this.accountKey.get()));
      }

      return serviceClientBuilder.retryOptions(this.getRequestRetryOptions()).buildClient();
   }
}
