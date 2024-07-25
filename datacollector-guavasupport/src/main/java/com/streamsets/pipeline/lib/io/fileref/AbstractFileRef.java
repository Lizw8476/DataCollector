package com.streamsets.pipeline.lib.io.fileref;

import com.streamsets.pipeline.api.FileRef;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.hashing.HashingUtil;
import java.io.IOException;
import java.io.InputStream;
import java.util.Set;

public abstract class AbstractFileRef extends FileRef {
   private final boolean createMetrics;
   private final long totalSizeInBytes;
   private final double rateLimit;
   private final boolean verifyChecksum;
   private final String checksum;
   private final HashingUtil.HashType checksumAlgorithm;
   private final Set supportedStreamClasses;

   public AbstractFileRef(Set supportedStreamClasses, int bufferSize, boolean createMetrics, long totalSizeInBytes, double rateLimit, boolean verifyChecksum, String checksum, HashingUtil.HashType checksumAlgorithm) {
      super(bufferSize);
      Utils.checkNotNull(supportedStreamClasses, "supportedStreamClasses");
      Utils.checkArgument(supportedStreamClasses.contains(InputStream.class), Utils.format("Input Stream should be at least supported by the File Ref {}", new Object[]{this.getClass().getName()}));
      this.supportedStreamClasses = supportedStreamClasses;
      this.createMetrics = createMetrics;
      this.totalSizeInBytes = totalSizeInBytes;
      this.rateLimit = rateLimit;
      this.verifyChecksum = verifyChecksum;
      this.checksum = checksum;
      this.checksumAlgorithm = checksumAlgorithm;
   }

   public Set getSupportedStreamClasses() {
      return this.supportedStreamClasses;
   }

   public AutoCloseable createInputStream(ProtoConfigurableEntity.Context context, Class streamClassType) throws IOException {
      Utils.checkArgument(this.supportedStreamClasses.contains(streamClassType), Utils.format("Stream class {} not supported for {}.", new Object[]{streamClassType, this.getClass().getName()}));
      AutoCloseable stream = this.createInputStream(streamClassType);
      stream = this.createMetrics ? new MetricEnabledWrapperStream(this.toString(), this.totalSizeInBytes, context, stream) : stream;
      stream = this.rateLimit > 0.0 ? new RateLimitingWrapperStream((AutoCloseable)stream, this.totalSizeInBytes, this.rateLimit) : stream;
      return (AutoCloseable)(this.verifyChecksum ? new VerifyChecksumWrapperStream((AutoCloseable)stream, this.checksum, this.checksumAlgorithm) : stream);
   }

   protected abstract AutoCloseable createInputStream(Class var1) throws IOException;

   public abstract static class Builder {
      protected int bufferSize = Integer.MAX_VALUE;
      protected boolean createMetrics = true;
      protected long totalSizeInBytes;
      protected boolean verifyChecksum = false;
      protected double rateLimit = -1.0;
      protected String checksum;
      protected HashingUtil.HashType checksumAlgorithm;

      public Builder bufferSize(int bufferSize) {
         this.bufferSize = bufferSize == -1 ? Integer.MAX_VALUE : bufferSize;
         return this;
      }

      public Builder createMetrics(boolean createMetrics) {
         this.createMetrics = createMetrics;
         return this;
      }

      public Builder rateLimit(double rateLimit) {
         this.rateLimit = rateLimit;
         return this;
      }

      public Builder verifyChecksum(boolean verifyChecksum) {
         this.verifyChecksum = verifyChecksum;
         return this;
      }

      public Builder totalSizeInBytes(long totalSizeInBytes) {
         this.totalSizeInBytes = totalSizeInBytes;
         return this;
      }

      public Builder checksum(String checksum) {
         Utils.checkArgument(this.verifyChecksum, "Verify Checksum should be true");
         Utils.checkNotNull(checksum, checksum);
         this.checksum = checksum;
         return this;
      }

      public Builder checksumAlgorithm(HashingUtil.HashType checksumAlgorithm) {
         Utils.checkArgument(this.verifyChecksum, "Verify Checksum should be true");
         Utils.checkNotNull(checksumAlgorithm, "checksumAlgorithm");
         this.checksumAlgorithm = checksumAlgorithm;
         return this;
      }

      public abstract AbstractFileRef build();
   }
}
