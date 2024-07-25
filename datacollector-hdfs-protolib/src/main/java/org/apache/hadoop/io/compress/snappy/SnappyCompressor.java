package org.apache.hadoop.io.compress.snappy;

import org.apache.hadoop.io.compress.AbstractCompressor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SnappyCompressor extends AbstractCompressor {
   private static final Logger LOG = LoggerFactory.getLogger(SnappyCompressor.class);

   public SnappyCompressor() {
      this(65536);
   }

   public SnappyCompressor(int bufferSize) {
      super(bufferSize);
   }

   protected Logger getLogger() {
      return LOG;
   }

   protected int compressBuffer(byte[] uncompressedBuf, int uncompressedBufLen, byte[] compressedBuf) {
      return (new io.airlift.compress.snappy.SnappyCompressor()).compress(uncompressedBuf, 0, uncompressedBufLen, compressedBuf, 0, compressedBuf.length);
   }
}
