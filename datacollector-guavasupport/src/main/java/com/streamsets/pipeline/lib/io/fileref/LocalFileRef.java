package com.streamsets.pipeline.lib.io.fileref;

import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.lib.hashing.HashingUtil;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.channels.ReadableByteChannel;

public class LocalFileRef extends AbstractSpoolerFileRef {
   private String filePath;

   public LocalFileRef(String filePath, int bufferSize, boolean createMetrics, long fileSize, double rateLimit, boolean verifyChecksum, String checksum, HashingUtil.HashType checksumAlgorithm) {
      super(ImmutableSet.of(InputStream.class, ReadableByteChannel.class), bufferSize, createMetrics, fileSize, rateLimit, verifyChecksum, checksum, checksumAlgorithm);
      this.filePath = filePath;
   }

   protected AutoCloseable createInputStream(Class streamClassType) throws IOException {
      return (AutoCloseable)(streamClassType.equals(ReadableByteChannel.class) ? (new FileInputStream(this.filePath)).getChannel() : new FileInputStream(this.filePath));
   }

   public String toString() {
      return "Local: '" + this.filePath + "'";
   }

   public boolean equals(Object o) {
      if (this == o) {
         return true;
      } else if (o != null && this.getClass() == o.getClass()) {
         LocalFileRef that = (LocalFileRef)o;
         return this.filePath != null ? this.filePath.equals(that.filePath) : that.filePath == null;
      } else {
         return false;
      }
   }

   public int hashCode() {
      return this.filePath != null ? this.filePath.hashCode() : 0;
   }

   public static final class Builder extends AbstractSpoolerFileRef.Builder {
      public LocalFileRef build() {
         return new LocalFileRef(this.filePath, this.bufferSize, this.createMetrics, this.totalSizeInBytes, this.rateLimit, this.verifyChecksum, this.checksum, this.checksumAlgorithm);
      }
   }
}
