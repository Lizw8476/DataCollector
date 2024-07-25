package com.streamsets.pipeline.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;
import org.apache.parquet.hadoop.metadata.CompressionCodecName;

@GenerateResourceBundle
public enum DestinationParquetCompressionCodec implements Label {
   UNCOMPRESSED("Uncompressed", CompressionCodecName.UNCOMPRESSED),
   GZIP("GZIP", CompressionCodecName.GZIP),
   LZO("LZO", CompressionCodecName.LZO),
   SNAPPY("Snappy", CompressionCodecName.SNAPPY);

   private final String label;
   private final CompressionCodecName compressionCodecName;

   private DestinationParquetCompressionCodec(String label, CompressionCodecName compressionCodecName) {
      this.label = label;
      this.compressionCodecName = compressionCodecName;
   }

   public String getLabel() {
      return this.label;
   }

   public CompressionCodecName getCompressionCodecName() {
      return this.compressionCodecName;
   }

   // $FF: synthetic method
   private static DestinationParquetCompressionCodec[] $values() {
      return new DestinationParquetCompressionCodec[]{UNCOMPRESSED, GZIP, LZO, SNAPPY};
   }
}
