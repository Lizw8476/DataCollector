package com.streamsets.pipeline.stage.destination.client.blob;

import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.lib.client.Util;
import com.streamsets.pipeline.lib.client.blob.BlobStorageAccessor;
import java.io.OutputStream;
import java.util.List;

public class BlockBlobStorageAccessorTarget extends BaseBlobStorageAccessorTarget {
   private static final String UNIQUE_ID_FORMATTER = "-%06d-%03d";
   private final String blobPrefix;
   private final String blobSuffix;
   private final boolean overwrite;
   private int counter = 0;

   public BlockBlobStorageAccessorTarget(BlobStorageAccessor blobStorageAccessor, String blobPrefix, String blobSuffix, boolean overwrite) {
      super(blobStorageAccessor);
      this.blobPrefix = blobPrefix;
      this.blobSuffix = blobSuffix;
      this.overwrite = overwrite;
   }

   public Blob nextBlob(Target.Context context) {
      String blobName = Util.createBlobName(this.blobPrefix, String.format("-%06d-%03d", this.counter++, context.getRunnerId()), this.blobSuffix);
      OutputStream outputStream = this.blobStorageAccessor.setObjectContent(blobName, this.overwrite);
      return new Blob(outputStream, blobName, this.getContainerName());
   }

   public void init(Target.Context context, List issues) {
   }
}
