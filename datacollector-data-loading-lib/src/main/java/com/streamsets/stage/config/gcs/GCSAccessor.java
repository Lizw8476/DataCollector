package com.streamsets.stage.config.gcs;

import com.google.api.gax.paging.Page;
import com.google.auth.Credentials;
import com.google.cloud.storage.Blob;
import com.google.cloud.storage.BlobId;
import com.google.cloud.storage.BlobInfo;
import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageException;
import com.google.cloud.storage.StorageOptions;
import com.google.cloud.storage.Storage.BlobListOption;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.stage.config.DataLoadingErrors;
import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class GCSAccessor implements Closeable {
   private final GCSCredentialConfigs credentialConfigs;
   private final GCSConnectionConfigs connectionConfigs;

   public void close() {
   }

   public static Builder builder() {
      return new Builder();
   }

   GCSAccessor(GCSCredentialConfigs credentialConfigs, GCSConnectionConfigs connectionConfigs) {
      this.credentialConfigs = credentialConfigs;
      this.connectionConfigs = connectionConfigs;
   }

   private Credentials getCredentials() {
      try {
         return this.credentialConfigs.getCredentialsProvider().getCredentials();
      } catch (IOException var2) {
         throw new StageException(GoogleErrors.GOOGLE_00, new Object[]{var2});
      }
   }

   public Uploader getUploader() {
      return this::createBlob;
   }

   private Blob createBlob(String projectId, String bucket, String blobKey, byte[] data, int offset, int len) {
      Utils.checkNotNull(projectId, "projectId");
      Utils.checkNotNull(bucket, "bucket");
      Utils.checkNotNull(blobKey, "blobKey");
      Utils.checkNotNull(data, "arr");

      try {
         Storage storage = (Storage)((StorageOptions.Builder)((StorageOptions.Builder)StorageOptions.newBuilder().setProjectId(projectId)).setCredentials(this.getCredentials())).build().getService();
         BlobId blobId = this.getBlobId(bucket, blobKey);
         BlobInfo blobInfo = BlobInfo.newBuilder(blobId).build();
         return storage.create(blobInfo, data, offset, len, new Storage.BlobTargetOption[0]);
      } catch (IllegalArgumentException | StorageException var10) {
         throw new StageException(GoogleErrors.GOOGLE_01, new Object[]{var10});
      }
   }

   public void deleteBlob(String projectId, String bucket, String blobKey) {
      try {
         Storage storage = (Storage)((StorageOptions.Builder)((StorageOptions.Builder)StorageOptions.newBuilder().setProjectId(projectId)).setCredentials(this.getCredentials())).build().getService();
         BlobId blobId = this.getBlobId(bucket, blobKey);
         storage.delete(blobId);
      } catch (StorageException var6) {
         throw new StageException(GoogleErrors.GOOGLE_02, new Object[]{bucket, blobKey, var6});
      }
   }

   public List list(String projectId, String bucket, String blobKey) {
      List fileList = new ArrayList();

      try {
         Storage storage = (Storage)((StorageOptions.Builder)((StorageOptions.Builder)StorageOptions.newBuilder().setProjectId(projectId)).setCredentials(this.getCredentials())).build().getService();
         BlobId blobId = this.getBlobId(bucket, blobKey);
         Page blobs = storage.list(blobId.getBucket(), new Storage.BlobListOption[]{BlobListOption.prefix(blobId.getName())});
         Iterator var8 = blobs.iterateAll().iterator();

         while(var8.hasNext()) {
            Blob blob = (Blob)var8.next();
            String blobName = blob.getName();
            int startIndex = blobName.indexOf(blobKey);
            if (startIndex >= 0) {
               int endIndex = blobName.length();
               fileList.add(blobName.substring(startIndex, endIndex));
            }
         }

         return fileList;
      } catch (StorageException var13) {
         throw new StageException(GoogleErrors.GOOGLE_03, new Object[]{bucket, blobKey, var13});
      }
   }

   public File downloadBlob(String projectId, String bucket, String blobKey) {
      try {
         Storage storage = (Storage)((StorageOptions.Builder)((StorageOptions.Builder)StorageOptions.newBuilder().setProjectId(projectId)).setCredentials(this.getCredentials())).build().getService();
         BlobId blobId = this.getBlobId(bucket, blobKey);
         Path path = this.createTempFile();
         storage.downloadTo(blobId, path, new Storage.BlobSourceOption[0]);
         return path.toFile();
      } catch (StorageException var7) {
         throw new StageException(GoogleErrors.GOOGLE_02, new Object[]{bucket, blobKey, var7});
      }
   }

   private BlobId getBlobId(String bucket, String blobKey) throws StorageException, IllegalArgumentException {
      String delimiter = bucket.endsWith("/") ? "" : "/";
      BlobId blobId;
      if (bucket.startsWith("gs://")) {
         blobId = BlobId.fromGsUtilUri(bucket + delimiter + blobKey);
      } else if (bucket.contains("/")) {
         blobId = BlobId.fromGsUtilUri("gs://" + bucket + delimiter + blobKey);
      } else {
         blobId = BlobId.of(bucket, blobKey);
      }

      return blobId;
   }

   private Path createTempFile() {
      try {
         Path path = Files.createTempFile("GCSStageFile", null);
         return path;
      } catch (IOException var3) {
         throw new StageException(DataLoadingErrors.DATA_LOADING_34, new Object[]{var3});
      }
   }

   public static class Builder {
      private GCSCredentialConfigs credentialConfigs;
      private GCSConnectionConfigs connectionConfigs;

      private Builder() {
      }

      public Builder setCredentialConfigs(GCSCredentialConfigs credentialConfigs) {
         this.credentialConfigs = credentialConfigs;
         return this;
      }

      public Builder setConnectionConfigs(GCSConnectionConfigs connectionConfigs) {
         this.connectionConfigs = connectionConfigs;
         return this;
      }

      public GCSAccessor build() {
         Utils.checkNotNull(this.credentialConfigs, "credentialConfigs");
         Utils.checkNotNull(this.connectionConfigs, "connectionConfigs");
         return new GCSAccessor(this.credentialConfigs, this.connectionConfigs);
      }

      // $FF: synthetic method
      Builder(Object x0) {
         this();
      }
   }

   public interface Uploader {
      Blob upload(String var1, String var2, String var3, byte[] var4, int var5, int var6) throws IOException;
   }
}
