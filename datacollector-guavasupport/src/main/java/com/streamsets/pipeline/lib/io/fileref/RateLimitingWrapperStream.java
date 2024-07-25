package com.streamsets.pipeline.lib.io.fileref;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.util.concurrent.RateLimiter;
import com.streamsets.pipeline.api.impl.Utils;

class RateLimitingWrapperStream extends AbstractPrePostReadOperationPerformingStream {
   private final RateLimiter rateLimiter;
   private long remainingStreamSize;

   RateLimitingWrapperStream(AutoCloseable stream, long totalStreamSize, double rateLimit) {
      super(stream);
      Utils.checkArgument(rateLimit > 0.0, "Rate limit for this stream should be greater than 0.");
      this.rateLimiter = RateLimiter.create(rateLimit);
      this.remainingStreamSize = totalStreamSize;
   }

   @VisibleForTesting
   void acquire(int bytesWishToBeRead) {
      this.rateLimiter.acquire(bytesWishToBeRead);
   }

   protected void performPreReadOperation(int bytesToBeRead) {
      int bytesWishToBeRead = (int)Math.min((long)bytesToBeRead, this.remainingStreamSize);
      if (bytesWishToBeRead > 0) {
         this.acquire(bytesWishToBeRead);
      }

   }

   protected void performPostReadOperation(int bytesRead) {
      this.remainingStreamSize -= (long)bytesRead;
   }
}
