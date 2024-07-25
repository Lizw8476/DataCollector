package com.streamsets.pipeline.lib.io.fileref;

import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.generator.StreamCloseEventHandler;
import com.streamsets.pipeline.lib.hashing.HashingUtil;
import java.io.IOException;

final class VerifyChecksumWrapperStream extends ChecksumCalculatingWrapperStream {
   private final String checksum;

   VerifyChecksumWrapperStream(AutoCloseable stream, String checksum, HashingUtil.HashType checksumAlgorithm) {
      super(stream, checksumAlgorithm, null);
      Utils.checkNotNull(checksum, "checksum");
      this.checksum = checksum;
   }

   public void close() throws IOException {
      super.close();
      String calculatedChecksum = this.getCalculatedChecksum();
      if (!calculatedChecksum.equals(this.checksum)) {
         throw new IOException(Utils.format("The checksum did not match. Expected: {}, Actual: {}", new Object[]{this.checksum, calculatedChecksum}));
      }
   }
}
