package com.streamsets.stage.config.azure.datalake;

import com.azure.core.util.Context;
import com.azure.storage.file.datalake.DataLakeServiceClient;
import com.azure.storage.file.datalake.models.ListPathsOptions;
import com.azure.storage.file.datalake.options.DataLakePathDeleteOptions;
import com.azure.storage.file.datalake.options.FileParallelUploadOptions;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.conf.connection.ADLSGen2Connection;
import com.streamsets.stage.config.azure.AzureAccessor;
import com.streamsets.stage.config.azure.AzureErrors;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.OutputStream;
import java.nio.file.Files;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DataLakeGen2Accessor implements AzureAccessor {
   private static final Logger LOG = LoggerFactory.getLogger(DataLakeGen2Accessor.class);
   private final DataLakeServiceClient serviceClient;

   public static Builder builder() {
      return new Builder();
   }

   public DataLakeGen2Accessor(ADLSGen2Connection connection) {
      this.serviceClient = connection.createADLSGen2ServiceClient();
   }

   public AzureAccessor.Uploader getUploader() {
      return (container, key, arr, offset, len) -> {
         Utils.checkNotNull(container, "container");
         Utils.checkNotNull(key, "key");
         Utils.checkNotNull(arr, "arr");

         try {
            return this.serviceClient.getFileSystemClient(container).getFileClient(key).uploadWithResponse(new FileParallelUploadOptions(new ByteArrayInputStream(arr, offset, len)), null, null);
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
         status = this.serviceClient.getFileSystemClient(container).getFileClient(key).deleteIfExistsWithResponse(new DataLakePathDeleteOptions(), null, null).getStatusCode();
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
         this.serviceClient.getFileSystemClient(container).listPaths((new ListPathsOptions()).setPath(prefix), null).forEach((item) -> {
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
         OutputStream targetStream = Files.newOutputStream(tmpFile.toPath());
         this.serviceClient.getFileSystemClient(container).getFileClient(key).read(targetStream);
         targetStream.close();
      } catch (Exception var5) {
         throw new StageException(AzureErrors.AZURE_06, new Object[]{container, key, var5});
      }
   }

   public int getContainerPropertiesStatus(String container) {
      return this.serviceClient.getFileSystemClient(container).getPropertiesWithResponse(null, null, null).getStatusCode();
   }

   public static class Builder {
      private ADLSGen2Connection connection;

      private Builder() {
      }

      public Builder setConnection(ADLSGen2Connection connection) {
         this.connection = connection;
         return this;
      }

      public DataLakeGen2Accessor build() {
         Utils.checkNotNull(this.connection, "connection");
         return new DataLakeGen2Accessor(this.connection);
      }

      // $FF: synthetic method
      Builder(Object x0) {
         this();
      }
   }
}
