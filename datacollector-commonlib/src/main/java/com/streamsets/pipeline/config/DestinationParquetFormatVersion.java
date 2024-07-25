package com.streamsets.pipeline.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;
import org.apache.parquet.column.ParquetProperties;
import org.apache.parquet.column.ParquetProperties.WriterVersion;

@GenerateResourceBundle
public enum DestinationParquetFormatVersion implements Label {
   PARQUET_1_0("1.0", WriterVersion.PARQUET_1_0),
   PARQUET_2_0("2.0", WriterVersion.PARQUET_2_0);

   private final String label;
   private final ParquetProperties.WriterVersion writerVersion;

   private DestinationParquetFormatVersion(String label, ParquetProperties.WriterVersion writerVersion) {
      this.label = label;
      this.writerVersion = writerVersion;
   }

   public String getLabel() {
      return this.label;
   }

   public ParquetProperties.WriterVersion getWriterVersion() {
      return this.writerVersion;
   }

   // $FF: synthetic method
   private static DestinationParquetFormatVersion[] $values() {
      return new DestinationParquetFormatVersion[]{PARQUET_1_0, PARQUET_2_0};
   }
}
