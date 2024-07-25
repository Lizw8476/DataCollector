package com.streamsets.pipeline.lib.generator.parquet;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum DestinationParquetSchemaSource implements Label {
   HEADER("Parquet Schema In Record Header"),
   INLINE("In Pipeline Configuration"),
   INFER("Infer from records");

   private final String label;

   private DestinationParquetSchemaSource(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static DestinationParquetSchemaSource[] $values() {
      return new DestinationParquetSchemaSource[]{HEADER, INLINE, INFER};
   }
}
