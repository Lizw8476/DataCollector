package com.streamsets.pipeline.stage.destination.cassandra;

import com.datastax.driver.core.ProtocolOptions;
import com.datastax.driver.core.ProtocolOptions.Compression;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum CassandraCompressionCodec implements Label {
   NONE("None", Compression.NONE),
   SNAPPY("Snappy", Compression.SNAPPY),
   LZ4("LZ4", Compression.LZ4);

   private final String label;
   private final ProtocolOptions.Compression codec;

   private CassandraCompressionCodec(String label, ProtocolOptions.Compression codec) {
      this.label = label;
      this.codec = codec;
   }

   public ProtocolOptions.Compression getCodec() {
      return this.codec;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static CassandraCompressionCodec[] $values() {
      return new CassandraCompressionCodec[]{NONE, SNAPPY, LZ4};
   }
}
