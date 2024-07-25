package org.apache.hadoop.io.compress;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import org.apache.hadoop.conf.Configurable;
import org.apache.hadoop.conf.Configuration;

public abstract class AbstractCodec implements Configurable, CompressionCodec {
   public static final String SDC = "SDC";
   private final Class compressorClass;
   private final Class decompressorClass;
   private final String defaultExtension;
   private Configuration conf;
   private int bufferSize = -1;

   public AbstractCodec(Class compressorClass, Class decompressorClass, String defaultExtension) {
      this.compressorClass = compressorClass;
      this.decompressorClass = decompressorClass;
      this.defaultExtension = defaultExtension;
   }

   public void setConf(Configuration conf) {
      this.conf = conf;
      this.init(conf);
      if (this.bufferSize == -1) {
         throw new IllegalStateException("The bufferSize has not been set by init()");
      }
   }

   protected abstract void init(Configuration var1);

   protected void setBufferSize(int bufferSize) {
      this.bufferSize = bufferSize;
   }

   protected int getBufferSize() {
      return this.bufferSize;
   }

   protected abstract int getCompressionOverhead();

   public Configuration getConf() {
      return this.conf;
   }

   public CompressionOutputStream createOutputStream(OutputStream out) throws IOException {
      return this.createOutputStream(out, this.createCompressor());
   }

   public CompressionOutputStream createOutputStream(OutputStream out, Compressor compressor) throws IOException {
      return new BlockCompressorStream(out, compressor, this.getBufferSize(), this.getCompressionOverhead());
   }

   public Class getCompressorType() {
      return this.compressorClass;
   }

   public CompressionInputStream createInputStream(InputStream in) throws IOException {
      return this.createInputStream(in, this.createDecompressor());
   }

   public CompressionInputStream createInputStream(InputStream in, Decompressor decompressor) throws IOException {
      return new BlockDecompressorStream(in, decompressor, this.getBufferSize());
   }

   public Class getDecompressorType() {
      return this.decompressorClass;
   }

   public String getDefaultExtension() {
      return this.defaultExtension;
   }
}
