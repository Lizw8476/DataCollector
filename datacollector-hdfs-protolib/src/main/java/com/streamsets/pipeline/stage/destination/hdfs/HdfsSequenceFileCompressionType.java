package com.streamsets.pipeline.stage.destination.hdfs;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;
import org.apache.hadoop.io.SequenceFile;
import org.apache.hadoop.io.SequenceFile.CompressionType;

@GenerateResourceBundle
public enum HdfsSequenceFileCompressionType implements Label {
   BLOCK("Block Compression", CompressionType.BLOCK),
   RECORD("Record Compression", CompressionType.RECORD);

   private final String label;
   private final SequenceFile.CompressionType type;

   private HdfsSequenceFileCompressionType(String label, SequenceFile.CompressionType type) {
      this.label = label;
      this.type = type;
   }

   public String getLabel() {
      return this.label;
   }

   public SequenceFile.CompressionType getType() {
      return this.type;
   }

   // $FF: synthetic method
   private static HdfsSequenceFileCompressionType[] $values() {
      return new HdfsSequenceFileCompressionType[]{BLOCK, RECORD};
   }
}
