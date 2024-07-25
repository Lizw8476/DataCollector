package com.streamsets.pipeline.stage.destination.hdfs;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;
import org.apache.hadoop.io.compress.BZip2Codec;
import org.apache.hadoop.io.compress.GzipCodec;
import org.apache.hadoop.io.compress.Lz4Codec;
import org.apache.hadoop.io.compress.SnappyCodec;

@GenerateResourceBundle
public enum CompressionMode implements Label {
   NONE("None", null),
   GZIP("Gzip", GzipCodec.class),
   BZIP2("Bzip2", BZip2Codec.class),
   SNAPPY("Snappy (Airlift Snappy)", SnappyCodec.class),
   LZ4("LZ4", Lz4Codec.class),
   OTHER("Other...", null);

   private final String label;
   private final Class codec;

   private CompressionMode(String label, Class codec) {
      this.label = label;
      this.codec = codec;
   }

   public Class getCodec() {
      return this.codec;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static CompressionMode[] $values() {
      return new CompressionMode[]{NONE, GZIP, BZIP2, SNAPPY, LZ4, OTHER};
   }
}
