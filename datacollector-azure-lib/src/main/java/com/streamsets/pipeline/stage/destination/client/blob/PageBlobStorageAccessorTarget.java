package com.streamsets.pipeline.stage.destination.client.blob;

import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.lib.client.Errors;
import com.streamsets.pipeline.lib.client.Util;
import com.streamsets.pipeline.lib.client.blob.BlobStorageAccessor;
import java.io.OutputStream;
import java.util.List;

public class PageBlobStorageAccessorTarget extends BaseBlobStorageAccessorTarget {
   private static final String UNIQUE_ID_FORMATTER = "-%03d";
   private final String blobPrefix;
   private final String blobSuffix;
   private final long totalSize;
   private final int pageSize;
   private boolean overwrite;
   private long startOffset = 0L;

   public PageBlobStorageAccessorTarget(BlobStorageAccessor blobStorageAccessor, String blobPrefix, String blobSuffix, boolean overwrite, long totalSize, int pageSize, long startOffset) {
      super(blobStorageAccessor);
      this.blobPrefix = blobPrefix;
      this.blobSuffix = blobSuffix;
      this.overwrite = overwrite;
      this.totalSize = totalSize;
      this.pageSize = pageSize;
      this.startOffset = startOffset;
   }

   public Blob nextBlob(Target.Context context) {
      String blobName = Util.createBlobName(this.blobPrefix, String.format("-%03d", context.getRunnerId()), this.blobSuffix);
      long endOffset = this.startOffset + (long)this.pageSize - 1L;
      OutputStream outputStream = this.blobStorageAccessor.pageObjectContent(blobName, this.overwrite, this.totalSize, this.startOffset, endOffset);
      this.overwrite = false;
      this.startOffset = endOffset + 1L;
      return new Blob(outputStream, blobName, this.getContainerName());
   }

   public void init(Target.Context context, List issues) {
      if (this.totalSize % 512L != 0L) {
         this.addUnalignedIssue(context, issues, "config.blobSize", "Blob Size");
      }

      if (this.pageSize % 512 != 0) {
         this.addUnalignedIssue(context, issues, "config.pageSize", "Page Size");
      }

      if (this.startOffset % 512L != 0L) {
         this.addUnalignedIssue(context, issues, "config.startOffset", "Start Offset");
      }

   }

   private void addUnalignedIssue(Target.Context context, List issues, String configName, String optionName) {
      issues.add(context.createConfigIssue("BLOB", configName, Errors.ADLS_17, new Object[]{optionName, 512}));
   }
}
