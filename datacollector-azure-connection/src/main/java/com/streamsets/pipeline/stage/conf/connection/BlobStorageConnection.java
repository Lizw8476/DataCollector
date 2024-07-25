package com.streamsets.pipeline.stage.conf.connection;

import com.azure.identity.ClientSecretCredential;
import com.azure.identity.ClientSecretCredentialBuilder;
import com.azure.identity.ManagedIdentityCredentialBuilder;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.BlobServiceClientBuilder;
import com.azure.storage.common.StorageSharedKeyCredential;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;

@ConnectionDef(
   label = "Azure Blob Storage",
   type = "STREAMSETS_BLOB_STORAGE",
   description = "Connects to Azure Blob Storage",
   version = 1,
   upgraderDef = "upgrader/BlobStorageConnection.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR, ConnectionEngine.TRANSFORMER}
)
@ConfigGroups(AzureConnectionGroups.class)
public class BlobStorageConnection extends AzureConnection {
   public static final String TYPE = "STREAMSETS_BLOB_STORAGE";
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      defaultValue = "example.blob.core.windows.net",
      label = "Account FQDN",
      description = "Fully qualified domain name of the Blob Storage account",
      displayPosition = 1,
      group = "#0"
   )
   public CredentialValue accountFQDN;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Use Custom Blob Service URL",
      description = "Needed when using a CDN custom domain",
      displayPosition = 10,
      group = "#0"
   )
   public boolean useCustomBlobServiceUrl;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.STRING,
      defaultValue = "https://[AZURE STORAGE ACCOUNT].blob.core.windows.net",
      label = "Custom Blob Service URL",
      description = "",
      displayPosition = 20,
      group = "#0",
      dependencies = {@Dependency(
   configName = "useCustomBlobServiceUrl",
   triggeredByValues = {"true"}
)}
   )
   public String blobServiceUrl;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "CLIENT",
      label = "Authentication Method",
      description = "Method used to authenticate connections to Azure",
      displayPosition = 4,
      group = "#0"
   )
   @ValueChooserModel(BlobStorageAuthenticationTypeValues.class)
   public BlobStorageAuthenticationType authMethod;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      defaultValue = "",
      label = "Azure SAS Token",
      displayPosition = 40,
      group = "#0",
      dependencies = {@Dependency(
   configName = "authMethod",
   triggeredByValues = {"SAS_TOKEN"}
)}
   )
   public CredentialValue sasToken;

   public String getAzureServiceUrl() throws StageException {
      return this.useCustomBlobServiceUrl ? this.blobServiceUrl : super.getAzureServiceUrl();
   }

   public String getAccountFqdn() {
      return this.accountFQDN.get();
   }

   public BlobServiceClient createBlobServiceClient() {
      BlobServiceClientBuilder serviceClientBuilder = (new BlobServiceClientBuilder()).endpoint(this.getAzureServiceUrl());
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
            break;
         case SAS_TOKEN:
            serviceClientBuilder.sasToken(this.sasToken.get());
      }

      return serviceClientBuilder.retryOptions(this.getRequestRetryOptions()).buildClient();
   }
}
