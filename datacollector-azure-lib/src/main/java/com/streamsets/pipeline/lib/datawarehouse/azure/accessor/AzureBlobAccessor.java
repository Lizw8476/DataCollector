package com.streamsets.pipeline.lib.datawarehouse.azure.accessor;

import com.azure.core.credential.TokenCredential;
import com.azure.identity.ClientSecretCredentialBuilder;
import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.BlobServiceClientBuilder;
import com.azure.storage.blob.models.AccessTier;
import com.azure.storage.blob.models.BlobHttpHeaders;
import com.azure.storage.blob.models.BlobRequestConditions;
import com.azure.storage.blob.models.DeleteSnapshotsOptionType;
import com.azure.storage.blob.models.ParallelTransferOptions;
import com.azure.storage.common.StorageSharedKeyCredential;
import com.streamsets.pipeline.api.Target;
import java.io.ByteArrayInputStream;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AzureBlobAccessor extends AzureAccessor {
   private static final Logger LOG = LoggerFactory.getLogger(AzureBlobAccessor.class);

   AzureBlobAccessor(AzureCredentialConfigs credentialsConfigs, AzureConnectionConfigs connectionConfigs, Target.Context context) {
      super(credentialsConfigs, connectionConfigs, context);
   }

   private BlobServiceClient getServiceClient(String sasToken) {
      BlobServiceClientBuilder serviceClientBuilder = (new BlobServiceClientBuilder()).endpoint(this.connectionConfigs.getAzureServiceUrl()).addPolicy(this.getUserAgentAppendPolicy());
      if (sasToken != null) {
         serviceClientBuilder.sasToken(sasToken);
      } else if (this.credentialConfigs.isUseAccountNameAndKey()) {
         StorageSharedKeyCredential credential = new StorageSharedKeyCredential(this.credentialConfigs.getAccountName(), this.credentialConfigs.getAccountKey().get());
         serviceClientBuilder.credential(credential);
      } else {
         ExecutorService executorService = Executors.newSingleThreadExecutor();
         TokenCredential credential = ((ClientSecretCredentialBuilder)((ClientSecretCredentialBuilder)((ClientSecretCredentialBuilder)(new ClientSecretCredentialBuilder()).clientId(this.credentialConfigs.getClientId().get())).clientSecret(this.credentialConfigs.getClientKey().get()).tenantId(this.credentialConfigs.getTenantId().get())).executorService(executorService)).build();
         serviceClientBuilder.credential(credential);
      }

      return serviceClientBuilder.buildClient();
   }

   public void getContainerProperties(String container, String sasToken) {
      BlobServiceClient serviceClient = this.getServiceClient(sasToken);
      BlobContainerClient containerClient = serviceClient.getBlobContainerClient(container);
      containerClient.getPropertiesWithResponse(null, null, this.getUserAgentAppendContext());
   }

   public void upload(String container, String blobKey, byte[] data, long offset, long length) {
      BlobServiceClient serviceClient = this.getServiceClient(null);
      BlobClient blobClient = serviceClient.getBlobContainerClient(container).getBlobClient(blobKey);
      blobClient.upload(new ByteArrayInputStream(data), length, true);
      blobClient.uploadWithResponse(new ByteArrayInputStream(data), length, null, null, null, null, new BlobRequestConditions(), null, this.getUserAgentAppendContext());
   }

   public void delete(String container, String blobKey) {
      BlobServiceClient serviceClient = this.getServiceClient(null);
      BlobClient blobClient = serviceClient.getBlobContainerClient(container).getBlobClient(blobKey);
      if ((Boolean)blobClient.existsWithResponse(null, this.getUserAgentAppendContext()).getValue()) {
         blobClient.deleteWithResponse(null, null, null, this.getUserAgentAppendContext());
      }

   }
}
