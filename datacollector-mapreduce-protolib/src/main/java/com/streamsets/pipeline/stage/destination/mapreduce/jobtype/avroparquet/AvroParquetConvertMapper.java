package com.streamsets.pipeline.stage.destination.mapreduce.jobtype.avroparquet;

import com.streamsets.pipeline.lib.util.AvroToParquetConverterUtil;
import com.streamsets.pipeline.stage.destination.mapreduce.jobtype.avroconvert.AvroConversionBaseMapper;
import java.io.IOException;
import org.apache.avro.Schema;
import org.apache.avro.generic.GenericRecord;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.mapreduce.Mapper;
import org.apache.parquet.hadoop.ParquetWriter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AvroParquetConvertMapper extends AvroConversionBaseMapper {
   private static final Logger LOG = LoggerFactory.getLogger(AvroParquetConvertMapper.class);
   private ParquetWriter parquetWriter;

   protected String getTempFilePrefix() {
      return ".avro_to_parquet_tmp_conversion_";
   }

   protected String getOutputFileSuffix() {
      return ".parquet";
   }

   protected void initializeWriter(Path tempFile, Schema avroSchema, Configuration conf, Mapper.Context context) throws IOException {
      ParquetWriter.Builder builder = AvroToParquetConverterUtil.initializeWriter(tempFile, avroSchema, conf);
      this.parquetWriter = builder.withConf(context.getConfiguration()).build();
   }

   protected void closeWriter() throws IOException {
      this.parquetWriter.close();
   }

   protected void handleAvroRecord(GenericRecord record) throws IOException {
      this.parquetWriter.write(record);
   }
}
