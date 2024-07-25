package com.streamsets.pipeline.stage.destination.client.blob;

import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.lib.client.Util;
import com.streamsets.pipeline.lib.client.blob.BlobStorageAccessor;
import java.io.OutputStream;
import java.util.List;

public class AppendBlobStorageAccessorTarget extends BaseBlobStorageAccessorTarget {
   private static final String UNIQUE_ID_FORMATTER = "-%03d";
   private final String blobPrefix;
   private final String blobSuffix;
   private boolean overwrite;

   public AppendBlobStorageAccessorTarget(BlobStorageAccessor blobStorageAccessor, String blobPrefix, String blobSuffix, boolean overwrite) {
      super(blobStorageAccessor);
      this.blobPrefix = blobPrefix;
      this.blobSuffix = blobSuffix;
      this.overwrite = overwrite;
   }

   public Blob nextBlob(Target.Context context) {
      String blobName = Util.createBlobName(this.blobPrefix, String.format("-%03d", context.getRunnerId()), this.blobSuffix);
      OutputStream outputStream = this.blobStorageAccessor.appendObjectContent(blobName, this.overwrite);
      this.overwrite = false;
      return new Blob(outputStream, blobName, this.getContainerName());
   }

   public void init(Target.Context context, List issues) {
   }
}
