package org.apache.hadoop.io.compress.lz4;

import net.jpountz.lz4.LZ4Compressor;
import net.jpountz.lz4.LZ4Factory;
import org.apache.hadoop.io.compress.AbstractCompressor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Lz4Compressor extends AbstractCompressor {
   private static final Logger LOG = LoggerFactory.getLogger(Lz4Compressor.class);
   private final LZ4Compressor compressor;

   public Lz4Compressor() {
      this(65536);
   }

   public Lz4Compressor(int bufferSize) {
      this(true, bufferSize, false);
   }

   public Lz4Compressor(boolean unsafe, int bufferSize, boolean useHC) {
      super(bufferSize);
      LZ4Factory factory = unsafe ? LZ4Factory.unsafeInstance() : LZ4Factory.safeInstance();
      this.compressor = useHC ? factory.highCompressor() : factory.fastCompressor();
   }

   protected Logger getLogger() {
      return LOG;
   }

   protected int compressBuffer(byte[] uncompressedBuf, int uncompressedBufLen, byte[] compressedBuf) {
      return this.compressor.compress(uncompressedBuf, 0, uncompressedBufLen, compressedBuf, 0);
   }
}
