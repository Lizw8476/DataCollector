package com.streamsets.pipeline.stage.processor.transformer;

import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.lib.hashing.HashingUtil;
import com.streamsets.pipeline.lib.io.fileref.AbstractFileRef;
import java.io.IOException;
import java.io.InputStream;

public class WholeFileTransformerFileRef extends AbstractFileRef {
   private String filePath;

   public WholeFileTransformerFileRef(String filePath, int bufferSize, boolean createMetrics, long totalSizeInBytes, double rateLimit, boolean verifyChecksum, String checksum, HashingUtil.HashType checksumAlgorithm) {
      super(ImmutableSet.of(InputStream.class), bufferSize, createMetrics, totalSizeInBytes, rateLimit, verifyChecksum, checksum, checksumAlgorithm);
      this.filePath = filePath;
   }

   public AutoCloseable createInputStream(Class streamClassType) throws IOException {
      return new WholeFileTransformerInputStream(this.filePath);
   }

   public String toString() {
      return "Whole File Transformer: Parquet, ";
   }

   public static final class Builder extends AbstractFileRef.Builder {
      private String filePath;

      public Builder filePath(String filePath) {
         this.filePath = filePath;
         return this;
      }

      public WholeFileTransformerFileRef build() {
         return new WholeFileTransformerFileRef(this.filePath, this.bufferSize, this.createMetrics, this.totalSizeInBytes, this.rateLimit, this.verifyChecksum, this.checksum, this.checksumAlgorithm);
      }
   }
}
