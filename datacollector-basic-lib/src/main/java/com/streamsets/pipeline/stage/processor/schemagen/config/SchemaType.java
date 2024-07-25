package com.streamsets.pipeline.stage.processor.schemagen.config;

import com.streamsets.pipeline.api.Label;
import com.streamsets.pipeline.stage.processor.schemagen.generators.AvroProcessorSchemaGenerator;
import com.streamsets.pipeline.stage.processor.schemagen.generators.ParquetProcessorSchemaGenerator;

public enum SchemaType implements Label {
   AVRO("Avro", AvroProcessorSchemaGenerator.class),
   PARQUET("Parquet", ParquetProcessorSchemaGenerator.class);

   private final String label;
   private final Class generator;

   private SchemaType(String label, Class generator) {
      this.label = label;
      this.generator = generator;
   }

   public String getLabel() {
      return this.label;
   }

   public Class getGenerator() {
      return this.generator;
   }

   // $FF: synthetic method
   private static SchemaType[] $values() {
      return new SchemaType[]{AVRO, PARQUET};
   }
}
