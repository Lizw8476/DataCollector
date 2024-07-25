package com.streamsets.pipeline.lib.dirspooler.client;

import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.dirspooler.client.accessor.ClientAccessor;
import com.streamsets.pipeline.lib.hashing.HashingUtil;
import com.streamsets.pipeline.lib.io.fileref.AbstractFileRef;
import java.io.IOException;
import java.io.InputStream;

public final class SpoolerFileRef extends AbstractFileRef {
   private final ClientAccessor accessor;
   private final SpoolerClientObject object;

   private SpoolerFileRef(ClientAccessor accessor, SpoolerClientObject object, int bufferSize, boolean createMetrics, long totalSizeInBytes, double rateLimit, boolean verifyChecksum, String checksum, HashingUtil.HashType checksumAlgorithm) {
      super(ImmutableSet.of(InputStream.class), bufferSize, createMetrics, totalSizeInBytes, rateLimit, verifyChecksum, checksum, checksumAlgorithm);
      this.accessor = accessor;
      this.object = object;
   }

   public AutoCloseable createInputStream(Class streamClassType) throws IOException {
      try {
         return this.accessor.getObjectContent(this.object.getKey());
      } catch (StageException var3) {
         throw new IOException(var3);
      }
   }

   public String toString() {
      return String.format("%s: Location='%s', ObjectKey='%s'", this.accessor.getClientName(), this.accessor.getClientLocation(), this.object.getKey());
   }

   public static Builder builder() {
      return new Builder();
   }

   // $FF: synthetic method
   SpoolerFileRef(ClientAccessor x0, SpoolerClientObject x1, int x2, boolean x3, long x4, double x5, boolean x6, String x7, HashingUtil.HashType x8, Object x9) {
      this(x0, x1, x2, x3, x4, x5, x6, x7, x8);
   }

   public static class Builder extends AbstractFileRef.Builder {
      private ClientAccessor accessor;
      private SpoolerClientObject object;

      public Builder accessor(ClientAccessor accessor) {
         this.accessor = accessor;
         return this;
      }

      public Builder spoolerObject(SpoolerClientObject object) {
         this.object = object;
         return this;
      }

      public SpoolerFileRef build() {
         return new SpoolerFileRef(this.accessor, this.object, this.bufferSize, this.createMetrics, this.totalSizeInBytes, this.rateLimit, this.verifyChecksum, this.checksum, this.checksumAlgorithm);
      }
   }
}
