package org.apache.hadoop.io.compress;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.io.compress.lz4.Lz4Compressor;
import org.apache.hadoop.io.compress.lz4.Lz4Decompressor;
import org.slf4j.LoggerFactory;

public class Lz4Codec extends AbstractCodec {
   private boolean unsafe;
   private boolean useHC;

   public Lz4Codec() {
      super(Lz4Compressor.class, Lz4Decompressor.class, ".lz4");
   }

   protected void init(Configuration conf) {
      int bufferSize = conf.getInt("io.compression.codec.lz4.buffersize", 262144);
      this.setBufferSize(bufferSize);
      this.unsafe = conf.getBoolean("sdc.io.compression.codec.lz4.unsafe", true);
      this.useHC = conf.getBoolean("io.compression.codec.lz4.use.lz4hc", false);
   }

   protected int getCompressionOverhead() {
      return this.getBufferSize() / 255 + 16;
   }

   public Compressor createCompressor() {
      return new Lz4Compressor(this.unsafe, this.getBufferSize(), this.useHC);
   }

   public Decompressor createDecompressor() {
      return new Lz4Decompressor(this.unsafe, this.getBufferSize());
   }

   public static boolean isNativeCodeLoaded() {
      return false;
   }

   static {
      LoggerFactory.getLogger(Lz4Codec.class).info("Using SDC Hadoop Lz4Codec");
   }
}
