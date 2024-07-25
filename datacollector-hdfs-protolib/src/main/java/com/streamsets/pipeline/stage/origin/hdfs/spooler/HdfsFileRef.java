package com.streamsets.pipeline.stage.origin.hdfs.spooler;

import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.lib.hashing.HashingUtil;
import com.streamsets.pipeline.lib.io.fileref.AbstractSpoolerFileRef;
import java.io.IOException;
import java.io.InputStream;
import org.apache.hadoop.fs.FSDataInputStream;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;

public class HdfsFileRef extends AbstractSpoolerFileRef {
   private String filePath;
   private FileSystem fs;

   public HdfsFileRef(FileSystem fs, String filePath, int bufferSize, boolean createMetrics, long fileSize, double rateLimit, boolean verifyChecksum, String checksum, HashingUtil.HashType checksumAlgorithm) {
      super(ImmutableSet.of(InputStream.class, FSDataInputStream.class), bufferSize, createMetrics, fileSize, rateLimit, verifyChecksum, checksum, checksumAlgorithm);
      this.fs = fs;
      this.filePath = filePath;
   }

   protected AutoCloseable createInputStream(Class streamClassType) throws IOException {
      return this.fs.open(new Path(this.filePath));
   }

   public String toString() {
      return "Hdfs: '" + this.filePath + "'";
   }

   public boolean equals(Object o) {
      if (this == o) {
         return true;
      } else if (o != null && this.getClass() == o.getClass()) {
         HdfsFileRef that = (HdfsFileRef)o;
         return this.filePath != null ? this.filePath.equals(that.filePath) : that.filePath == null;
      } else {
         return false;
      }
   }

   public int hashCode() {
      return this.filePath != null ? this.filePath.hashCode() : 0;
   }

   public static final class Builder extends AbstractSpoolerFileRef.Builder {
      private FileSystem fs;

      public Builder fileSystem(FileSystem fs) {
         this.fs = fs;
         return this;
      }

      public HdfsFileRef build() {
         return new HdfsFileRef(this.fs, this.filePath, this.bufferSize, this.createMetrics, this.totalSizeInBytes, this.rateLimit, this.verifyChecksum, this.checksum, this.checksumAlgorithm);
      }
   }
}
