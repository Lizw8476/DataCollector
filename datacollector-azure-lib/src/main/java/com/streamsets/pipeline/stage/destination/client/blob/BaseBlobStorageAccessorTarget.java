package com.streamsets.pipeline.stage.destination.client.blob;

import com.streamsets.pipeline.lib.client.blob.BlobStorageAccessor;

public abstract class BaseBlobStorageAccessorTarget implements BlobStorageAccessorTarget {
   protected final BlobStorageAccessor blobStorageAccessor;

   public BaseBlobStorageAccessorTarget(BlobStorageAccessor blobStorageAccessor) {
      this.blobStorageAccessor = blobStorageAccessor;
   }

   public String getContainerName() {
      return this.blobStorageAccessor.getClientLocation();
   }
}
