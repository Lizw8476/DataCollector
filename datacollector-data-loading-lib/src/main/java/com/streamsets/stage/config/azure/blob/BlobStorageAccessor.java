package com.streamsets.stage.config.azure.blob;

import com.azure.core.util.Context;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.models.BlobRequestConditions;
import com.azure.storage.blob.models.DeleteSnapshotsOptionType;
import com.azure.storage.blob.models.ListBlobsOptions;
import com.azure.storage.blob.options.BlobParallelUploadOptions;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.conf.connection.BlobStorageConnection;
import com.streamsets.stage.config.azure.AzureAccessor;
import com.streamsets.stage.config.azure.AzureErrors;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BlobStorageAccessor implements AzureAccessor {
   private static final Logger LOG = LoggerFactory.getLogger(BlobStorageAccessor.class);
   private final BlobServiceClient blobServiceClient;

   public static Builder builder() {
      return new Builder();
   }

   public BlobStorageAccessor(BlobStorageConnection connection) {
      this.blobServiceClient = connection.createBlobServiceClient();
   }

   public AzureAccessor.Uploader getUploader() {
      return (container, key, arr, offset, len) -> {
         Utils.checkNotNull(container, "container");
         Utils.checkNotNull(key, "key");
         Utils.checkNotNull(arr, "arr");

         try {
            return this.blobServiceClient.getBlobContainerClient(container).getBlobClient(key).uploadWithResponse(new BlobParallelUploadOptions(new ByteArrayInputStream(arr, offset, len)), null, null);
         } catch (StageException var7) {
            throw var7;
         } catch (Exception var8) {
            throw new StageException(AzureErrors.AZURE_01, new Object[]{var8});
         }
      };
   }

   public void delete(String container, String key) throws StageException {
      int status;
      try {
         status = this.blobServiceClient.getBlobContainerClient(container).getBlobClient(key).deleteIfExistsWithResponse(DeleteSnapshotsOptionType.INCLUDE, new BlobRequestConditions(), null, null).getStatusCode();
      } catch (Exception var5) {
         throw new StageException(AzureErrors.AZURE_01, new Object[]{var5});
      }

      switch (status) {
         case 200:
         case 202:
         case 204:
            return;
         case 201:
         case 203:
         default:
            throw new StageException(AzureErrors.AZURE_02, new Object[]{container, key, status});
      }
   }

   public List list(String container, String prefix) throws StageException {
      List result = new ArrayList();

      try {
         this.blobServiceClient.getBlobContainerClient(container).listBlobs((new ListBlobsOptions()).setPrefix(prefix), null).forEach((item) -> {
            result.add(item.getName());
         });
      } catch (Exception var5) {
         throw new StageException(AzureErrors.AZURE_05, new Object[]{container, prefix, var5});
      }

      Collections.sort(result);
      return result;
   }

   public void download(String container, String key, File tmpFile) throws StageException {
      try {
         this.blobServiceClient.getBlobContainerClient(container).getBlobClient(key).downloadToFile(tmpFile.getPath(), true);
      } catch (Exception var5) {
         throw new StageException(AzureErrors.AZURE_06, new Object[]{container, key, var5});
      }
   }

   public int getContainerPropertiesStatus(String container) {
      return this.blobServiceClient.getBlobContainerClient(container).getPropertiesWithResponse(null, null, null).getStatusCode();
   }

   public static class Builder {
      private BlobStorageConnection connection;

      private Builder() {
      }

      public Builder setConnection(BlobStorageConnection connection) {
         this.connection = connection;
         return this;
      }

      public BlobStorageAccessor build() {
         Utils.checkNotNull(this.connection, "connection");
         return new BlobStorageAccessor(this.connection);
      }

      // $FF: synthetic method
      Builder(Object x0) {
         this();
      }
   }
}
