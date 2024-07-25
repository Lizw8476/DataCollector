package com.streamsets.pipeline.stage.cloudstorage.origin;

import com.google.cloud.storage.Blob;
import com.google.cloud.storage.BlobId;
import com.google.cloud.storage.Storage;
import com.streamsets.pipeline.stage.cloudstorage.lib.GcsUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class GCSObjectPostProcessingHandler {
   private static final Logger LOG = LoggerFactory.getLogger(GCSObjectPostProcessingHandler.class);
   private static final String BLOB_PATH_TEMPLATE = "gs://%s/%s";
   private final Storage storage;
   private final GCSPostProcessing gcsPostProcessingConfig;

   GCSObjectPostProcessingHandler(Storage storage, GCSPostProcessing gcsPostProcessing) {
      this.storage = storage;
      this.gcsPostProcessingConfig = gcsPostProcessing;
   }

   private void delete(BlobId blobId) {
      LOG.debug("Deleting object '{}'", String.format("gs://%s/%s", blobId.getBucket(), blobId.getName()));
      boolean deleted = this.storage.delete(blobId);
      if (!deleted) {
         LOG.error("Cannot delete object '{}'", String.format("gs://%s/%s", blobId.getBucket(), blobId.getName()));
      }

   }

   private void copy(BlobId sourceBlobId, String destinationBucket, String destinationPath, boolean deleteSource) {
      LOG.debug("Copying object '{}' to Object '{}'", String.format("gs://%s/%s", sourceBlobId.getBucket(), sourceBlobId.getName()), String.format("gs://%s/%s", destinationBucket, destinationPath));
      Storage.CopyRequest copyRequest = (new Storage.CopyRequest.Builder()).setSource(sourceBlobId).setTarget(BlobId.of(destinationBucket, destinationPath)).build();
      Blob destinationBlob = this.storage.copy(copyRequest).getResult();
      LOG.debug("Copied object '{}' to Object '{}'", String.format("gs://%s/%s", sourceBlobId.getBucket(), sourceBlobId.getName()), String.format("gs://%s/%s", destinationBlob.getBlobId().getBucket(), destinationBlob.getBlobId().getName()));
      if (deleteSource) {
         this.delete(sourceBlobId);
      }

   }

   private String getDestinationPath(BlobId sourceId, String destPrefix) {
      String fileName = sourceId.getName().substring(sourceId.getName().lastIndexOf("/") + 1, sourceId.getName().length());
      return GcsUtil.normalizePrefix(destPrefix) + fileName;
   }

   void postProcessBlob(BlobId blobId) {
      switch (this.gcsPostProcessingConfig.getPostProcessingOption()) {
         case NONE:
         default:
            break;
         case ARCHIVE:
            this.handleArchive(blobId);
            break;
         case DELETE:
            this.delete(blobId);
      }

   }

   private void handleArchive(BlobId blobId) {
      String destinationPath = this.getDestinationPath(blobId, this.gcsPostProcessingConfig.getPostProcessPrefix());
      switch (this.gcsPostProcessingConfig.getGCSArchivingOption()) {
         case COPY_TO_BUCKET:
            this.copy(blobId, this.gcsPostProcessingConfig.getPostProcessBucket(), destinationPath, false);
            break;
         case MOVE_TO_BUCKET:
            this.copy(blobId, this.gcsPostProcessingConfig.getPostProcessBucket(), destinationPath, true);
            break;
         case COPY_TO_PREFIX:
            this.copy(blobId, blobId.getBucket(), destinationPath, false);
            break;
         case MOVE_TO_PREFIX:
            this.copy(blobId, blobId.getBucket(), destinationPath, true);
      }

   }
}
