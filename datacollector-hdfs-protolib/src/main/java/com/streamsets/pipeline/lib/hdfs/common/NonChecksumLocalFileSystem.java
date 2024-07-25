package com.streamsets.pipeline.lib.hdfs.common;

import org.apache.hadoop.fs.LocalFileSystem;

public final class NonChecksumLocalFileSystem extends LocalFileSystem {
   public NonChecksumLocalFileSystem() {
      this.setWriteChecksum(false);
      this.setVerifyChecksum(false);
   }
}
