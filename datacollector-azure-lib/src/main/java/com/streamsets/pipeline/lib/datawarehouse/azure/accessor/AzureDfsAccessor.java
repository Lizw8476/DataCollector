package com.streamsets.pipeline.lib.datawarehouse.azure.accessor;

import com.azure.core.credential.TokenCredential;
import com.azure.identity.ClientSecretCredentialBuilder;
import com.azure.storage.common.StorageSharedKeyCredential;
import com.azure.storage.file.datalake.DataLakeFileClient;
import com.azure.storage.file.datalake.DataLakeFileSystemClient;
import com.azure.storage.file.datalake.DataLakeServiceClient;
import com.azure.storage.file.datalake.DataLakeServiceClientBuilder;
import com.azure.storage.file.datalake.models.DataLakeRequestConditions;
import com.azure.storage.file.datalake.models.PathHttpHeaders;
import com.streamsets.pipeline.api.Target;
import java.io.ByteArrayInputStream;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AzureDfsAccessor extends AzureAccessor {
   private static final Logger LOG = LoggerFactory.getLogger(AzureDfsAccessor.class);

   AzureDfsAccessor(AzureCredentialConfigs credentialsConfigs, AzureConnectionConfigs connectionConfigs, Target.Context context) {
      super(credentialsConfigs, connectionConfigs, context);
   }

   private DataLakeServiceClient getServiceClient(String sasToken) {
      DataLakeServiceClientBuilder serviceClientBuilder = (new DataLakeServiceClientBuilder()).endpoint(this.connectionConfigs.getAzureServiceUrl()).addPolicy(this.getUserAgentAppendPolicy());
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
      DataLakeServiceClient serviceClient = this.getServiceClient(sasToken);
      DataLakeFileSystemClient fsClient = serviceClient.getFileSystemClient(container);
      fsClient.getPropertiesWithResponse(null, null, this.getUserAgentAppendContext());
   }

   public void upload(String container, String blobKey, byte[] data, long offset, long length) {
      DataLakeServiceClient serviceClient = this.getServiceClient(null);
      DataLakeFileClient fileClient = serviceClient.getFileSystemClient(container).getFileClient(blobKey);
      if (!(Boolean)fileClient.existsWithResponse(null, this.getUserAgentAppendContext()).getValue()) {
         fileClient.createWithResponse(null, null, null, null, (new DataLakeRequestConditions()).setIfNoneMatch("*"), null, this.getUserAgentAppendContext());
      }

      fileClient.appendWithResponse(new ByteArrayInputStream(data), offset, length, (byte[])null, null, null, this.getUserAgentAppendContext());
      fileClient.flushWithResponse(length, false, false, null, new DataLakeRequestConditions(), null, this.getUserAgentAppendContext());
   }

   public void delete(String container, String blobKey) {
      DataLakeServiceClient serviceClient = this.getServiceClient(null);
      DataLakeFileClient fileClient = serviceClient.getFileSystemClient(container).getFileClient(blobKey);
      if ((Boolean)fileClient.existsWithResponse(null, this.getUserAgentAppendContext()).getValue()) {
         fileClient.deleteWithResponse(null, null, this.getUserAgentAppendContext());
      }

   }
}
