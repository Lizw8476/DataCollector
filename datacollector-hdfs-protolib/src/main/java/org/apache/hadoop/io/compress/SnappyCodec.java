package org.apache.hadoop.io.compress;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.io.compress.snappy.SnappyCompressor;
import org.apache.hadoop.io.compress.snappy.SnappyDecompressor;
import org.slf4j.LoggerFactory;

public class SnappyCodec extends AbstractCodec {
   public SnappyCodec() {
      super(SnappyCompressor.class, SnappyDecompressor.class, ".snappy");
   }

   protected void init(Configuration conf) {
      int bufferSize = conf.getInt("io.compression.codec.snappy.buffersize", 262144);
      this.setBufferSize(bufferSize);
   }

   protected int getCompressionOverhead() {
      return this.getBufferSize() / 6 + 32;
   }

   public Compressor createCompressor() {
      return new SnappyCompressor(this.getBufferSize());
   }

   public Decompressor createDecompressor() {
      return new SnappyDecompressor(this.getBufferSize());
   }

   public static boolean isNativeCodeLoaded() {
      return false;
   }

   static {
      LoggerFactory.getLogger(SnappyCodec.class).info("Using SDC Hadoop SnappyCodec");
   }
}
