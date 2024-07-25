package com.streamsets.pipeline.stage.destination.client.blob;

import com.streamsets.pipeline.lib.client.blob.BlobStorageAccessor;

public class BlobStorageAccessorTargetFactory {
   public static BlobStorageAccessorTarget createBlockBlobStorageAccessorTarget(BlobStorageTargetConfigBean config, BlobStorageAccessor blobStorageAccessor) {
      return new BlockBlobStorageAccessorTarget(blobStorageAccessor, config.blobPrefix, config.blobSuffix, config.overwrite);
   }

   public static BlobStorageAccessorTarget createAppendBlobStorageAccessorTarget(BlobStorageTargetConfigBean config, BlobStorageAccessor blobStorageAccessor) {
      return new AppendBlobStorageAccessorTarget(blobStorageAccessor, config.blobPrefix, config.blobSuffix, config.overwrite);
   }

   public static BlobStorageAccessorTarget createPageBlobStorageAccessorTarget(BlobStorageTargetConfigBean config, BlobStorageAccessor blobStorageAccessor) {
      return new PageBlobStorageAccessorTarget(blobStorageAccessor, config.blobPrefix, config.blobSuffix, config.overwrite, config.blobSize, config.pageSize, config.startOffset);
   }
}
