package com.streamsets.pipeline.lib.io.fileref;

import com.streamsets.pipeline.lib.hashing.HashingUtil;
import java.util.Set;

public abstract class AbstractSpoolerFileRef extends AbstractFileRef {
   public AbstractSpoolerFileRef(Set supportedStreamClasses, int bufferSize, boolean createMetrics, long fileSize, double rateLimit, boolean verifyChecksum, String checksum, HashingUtil.HashType checksumAlgorithm) {
      super(supportedStreamClasses, bufferSize, createMetrics, fileSize, rateLimit, verifyChecksum, checksum, checksumAlgorithm);
   }

   public abstract static class Builder extends AbstractFileRef.Builder {
      protected String filePath;

      public Builder filePath(String filePath) {
         this.filePath = filePath;
         return this;
      }
   }
}
