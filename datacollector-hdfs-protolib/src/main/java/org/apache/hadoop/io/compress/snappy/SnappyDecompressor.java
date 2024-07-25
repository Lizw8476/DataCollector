package org.apache.hadoop.io.compress.snappy;

import org.apache.hadoop.io.compress.AbstractDecompressor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SnappyDecompressor extends AbstractDecompressor {
   private static final Logger LOG = LoggerFactory.getLogger(SnappyDecompressor.class);

   public SnappyDecompressor() {
      this(65536);
   }

   public SnappyDecompressor(int bufferSize) {
      super(bufferSize);
   }

   protected Logger getLogger() {
      return LOG;
   }

   protected int decompressBuffer(byte[] compressedBuf, int compressedBufLen, byte[] uncompressedBuf) {
      return (new io.airlift.compress.snappy.SnappyDecompressor()).decompress(compressedBuf, 0, compressedBufLen, uncompressedBuf, 0, uncompressedBuf.length);
   }
}
