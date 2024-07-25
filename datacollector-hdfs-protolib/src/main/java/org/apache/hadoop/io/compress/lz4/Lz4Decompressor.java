package org.apache.hadoop.io.compress.lz4;

import net.jpountz.lz4.LZ4Factory;
import net.jpountz.lz4.LZ4SafeDecompressor;
import org.apache.hadoop.io.compress.AbstractDecompressor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Lz4Decompressor extends AbstractDecompressor {
   private static final Logger LOG = LoggerFactory.getLogger(Lz4Decompressor.class);
   private final LZ4SafeDecompressor decompressor;

   public Lz4Decompressor() {
      this(65536);
   }

   public Lz4Decompressor(int bufferSize) {
      this(true, bufferSize);
   }

   public Lz4Decompressor(boolean unsafe, int bufferSize) {
      super(bufferSize);
      LZ4Factory factory = unsafe ? LZ4Factory.unsafeInstance() : LZ4Factory.safeInstance();
      this.decompressor = factory.safeDecompressor();
   }

   protected Logger getLogger() {
      return LOG;
   }

   protected int decompressBuffer(byte[] compressedBuf, int compressedBufLen, byte[] uncompressedBuf) {
      return this.decompressor.decompress(compressedBuf, 0, compressedBufLen, uncompressedBuf, 0);
   }
}
