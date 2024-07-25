package com.streamsets.pipeline.lib.util;

import io.airlift.compress.snappy.SnappyCompressor;
import io.airlift.compress.snappy.SnappyDecompressor;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.zip.CRC32;
import org.apache.avro.file.Codec;
import org.apache.avro.file.CodecFactory;

public class AvroJavaSnappyCodec extends Codec {
   private CRC32 crc32;

   public static void initialize() {
   }

   private AvroJavaSnappyCodec() {
      this.crc32 = new CRC32();
   }

   public String getName() {
      return "snappy";
   }

   public ByteBuffer compress(ByteBuffer in) throws IOException {
      SnappyCompressor snappyCompressor = new SnappyCompressor();
      int outLength = snappyCompressor.maxCompressedLength(in.remaining()) + 4;
      ByteBuffer out = ByteBuffer.allocate(outLength);
      int size = snappyCompressor.compress(in.array(), in.position(), in.remaining(), out.array(), 0, outLength);
      this.crc32.reset();
      this.crc32.update(in.array(), in.position(), in.remaining());
      out.putInt(size, (int)this.crc32.getValue());
      out.limit(size + 4);
      return out;
   }

   public ByteBuffer decompress(ByteBuffer in) throws IOException {
      SnappyDecompressor snappyDecompressor = new SnappyDecompressor();
      int outLength = SnappyDecompressor.getUncompressedLength(in.array(), in.position());
      ByteBuffer out = ByteBuffer.allocate(outLength);
      int size = snappyDecompressor.decompress(in.array(), in.position(), in.remaining() - 4, out.array(), 0, outLength);
      out.limit(size);
      this.crc32.reset();
      this.crc32.update(out.array(), 0, size);
      if (in.getInt(in.limit() - 4) != (int)this.crc32.getValue()) {
         throw new IOException("Checksum failure");
      } else {
         return out;
      }
   }

   public int hashCode() {
      return this.getName().hashCode();
   }

   public boolean equals(Object obj) {
      if (this == obj) {
         return true;
      } else {
         return this.getClass() == obj.getClass();
      }
   }

   // $FF: synthetic method
   AvroJavaSnappyCodec(Object x0) {
      this();
   }

   static {
      CodecFactory.addCodec("snappy", new Option());
   }

   static class Option extends CodecFactory {
      protected Codec createInstance() {
         return new AvroJavaSnappyCodec();
      }
   }
}
