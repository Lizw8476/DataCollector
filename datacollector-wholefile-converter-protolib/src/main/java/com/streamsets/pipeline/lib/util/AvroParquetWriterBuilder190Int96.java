package com.streamsets.pipeline.lib.util;

import org.apache.avro.Schema;
import org.apache.avro.generic.GenericData;
import org.apache.avro.specific.SpecificData;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.Path;
import org.apache.parquet.avro.AvroSchemaConverter190Int96Avro17;
import org.apache.parquet.avro.AvroSchemaConverter190Int96Avro18;
import org.apache.parquet.avro.AvroWriteSupportInt96Avro17;
import org.apache.parquet.avro.AvroWriteSupportInt96Avro18;
import org.apache.parquet.hadoop.ParquetWriter;
import org.apache.parquet.hadoop.api.WriteSupport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AvroParquetWriterBuilder190Int96 extends ParquetWriter.Builder {
   private static final Logger LOG = LoggerFactory.getLogger(AvroParquetWriterBuilder190Int96.class);
   private Schema schema;
   private GenericData model;
   private String timeZoneId;

   public AvroParquetWriterBuilder190Int96(Path file) {
      this(file, null);
   }

   public AvroParquetWriterBuilder190Int96(Path file, String timeZoneId) {
      super(file);
      this.schema = null;
      this.model = SpecificData.get();
      this.timeZoneId = timeZoneId;
   }

   public AvroParquetWriterBuilder190Int96 withSchema(Schema schema) {
      this.schema = schema;
      return this;
   }

   public AvroParquetWriterBuilder190Int96 withDataModel(GenericData model) {
      this.model = model;
      return this;
   }

   protected AvroParquetWriterBuilder190Int96 self() {
      return this;
   }

   protected WriteSupport getWriteSupport(Configuration conf) {
      AvroLogicalTypeSupport avroLogicalTypeSupport = AvroLogicalTypeSupport.getAvroLogicalTypeSupport();
      if (avroLogicalTypeSupport.isLogicalTypeSupported()) {
         LOG.debug("Returning write support with converter = AvroSchemaConverter190Int96Avro18");
         return new AvroWriteSupportInt96Avro18((new AvroSchemaConverter190Int96Avro18(conf)).convert(this.schema), this.schema, this.model, this.timeZoneId);
      } else {
         LOG.debug("Returning write support with converter = AvroSchemaConverter190Int96Avro17");
         return new AvroWriteSupportInt96Avro17((new AvroSchemaConverter190Int96Avro17(conf)).convert(this.schema), this.schema, this.model, this.timeZoneId);
      }
   }
}
