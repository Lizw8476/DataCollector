package com.streamsets.pipeline.stage.destination.pulsar;

import com.streamsets.pipeline.api.Label;
import org.apache.pulsar.client.api.CompressionType;

public enum PulsarCompressionType implements Label {
   NONE("None", CompressionType.NONE),
   LZ4("LZ4", CompressionType.LZ4),
   ZLIB("ZLIB", CompressionType.ZLIB);

   private final String label;
   private final CompressionType compressionType;

   private PulsarCompressionType(String label, CompressionType compressionType) {
      this.label = label;
      this.compressionType = compressionType;
   }

   public String getLabel() {
      return this.label;
   }

   public CompressionType getCompressionType() {
      return this.compressionType;
   }

   // $FF: synthetic method
   private static PulsarCompressionType[] $values() {
      return new PulsarCompressionType[]{NONE, LZ4, ZLIB};
   }
}
