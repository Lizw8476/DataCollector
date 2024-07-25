package com.streamsets.pipeline.lib.util;

import org.apache.avro.Schema;
import org.apache.avro.generic.GenericData;
import org.apache.avro.specific.SpecificData;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.Path;
import org.apache.parquet.avro.AvroSchemaConverterLogicalTypesPre19;
import org.apache.parquet.avro.AvroWriteSupport;
import org.apache.parquet.hadoop.ParquetWriter;
import org.apache.parquet.hadoop.api.WriteSupport;

public class AvroParquetWriterBuilder extends ParquetWriter.Builder {
   private Schema schema = null;
   private GenericData model = SpecificData.get();

   public AvroParquetWriterBuilder(Path file) {
      super(file);
   }

   public AvroParquetWriterBuilder withSchema(Schema schema) {
      this.schema = schema;
      return this;
   }

   public AvroParquetWriterBuilder withDataModel(GenericData model) {
      this.model = model;
      return this;
   }

   protected AvroParquetWriterBuilder self() {
      return this;
   }

   protected WriteSupport getWriteSupport(Configuration conf) {
      return new AvroWriteSupport((new AvroSchemaConverterLogicalTypesPre19(conf)).convert(this.schema), this.schema, this.model);
   }
}
