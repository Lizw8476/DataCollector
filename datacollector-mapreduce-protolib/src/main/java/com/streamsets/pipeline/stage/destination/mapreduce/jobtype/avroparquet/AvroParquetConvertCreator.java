package com.streamsets.pipeline.stage.destination.mapreduce.jobtype.avroparquet;

import com.streamsets.pipeline.lib.util.AvroLogicalTypeSupport;
import com.streamsets.pipeline.lib.util.AvroParquetWriterBuilder190Int96;
import com.streamsets.pipeline.lib.util.AvroToParquetConverterUtil;
import com.streamsets.pipeline.stage.destination.mapreduce.MapreduceUtils;
import com.streamsets.pipeline.stage.destination.mapreduce.jobtype.avroconvert.AvroConversionBaseCreator;
import com.streamsets.pipeline.stage.destination.mapreduce.jobtype.avroconvert.AvroConversionInputFormat;
import org.apache.avro.mapred.FsInput;
import org.apache.hadoop.conf.Configuration;
import org.apache.parquet.SemanticVersion;
import org.apache.parquet.avro.AvroParquetWriter;
import org.apache.parquet.avro.AvroSchemaConverter190Int96Avro18;
import org.apache.parquet.bytes.BytesInput;
import org.apache.parquet.column.ParquetProperties;
import org.apache.parquet.format.CompressionCodec;
import org.apache.parquet.hadoop.ParquetWriter;

public class AvroParquetConvertCreator extends AvroConversionBaseCreator {
   protected void addNecessaryJarsToJob(Configuration conf) {
      MapreduceUtils.addJarsToJob(conf, SemanticVersion.class, ParquetWriter.class, AvroParquetWriter.class, AvroParquetWriterBuilder190Int96.class, AvroSchemaConverter190Int96Avro18.class, FsInput.class, CompressionCodec.class, ParquetProperties.class, BytesInput.class, AvroToParquetConverterUtil.class, AvroLogicalTypeSupport.class);
   }

   protected Class getInputFormatClass() {
      return AvroConversionInputFormat.class;
   }

   protected Class getMapperClass() {
      return AvroParquetConvertMapper.class;
   }
}
