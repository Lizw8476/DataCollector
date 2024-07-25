package com.streamsets.pipeline.stage.destination.mapreduce.jobtype.avroorc;

import com.streamsets.pipeline.lib.util.avroorc.AvroToOrcRecordConverter;
import com.streamsets.pipeline.stage.destination.mapreduce.jobtype.avroconvert.AvroConversionBaseMapper;
import java.io.IOException;
import java.util.Properties;
import org.apache.avro.Schema;
import org.apache.avro.generic.GenericRecord;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.mapreduce.Mapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AvroOrcConvertMapper extends AvroConversionBaseMapper {
   private static final Logger LOG = LoggerFactory.getLogger(AvroOrcConvertMapper.class);
   private AvroToOrcRecordConverter avroOrcRecordConverter;

   protected String getTempFilePrefix() {
      return ".avro_to_orc_tmp_conversion_";
   }

   protected String getOutputFileSuffix() {
      return ".orc";
   }

   protected void initializeWriter(Path tempFile, Schema avroSchema, Configuration conf, Mapper.Context context) throws IOException {
      int batchSize = 100000;
      if (this.propertyDefined(conf, AvroOrcConstants.ORC_BATCH_SIZE)) {
         batchSize = conf.getInt(AvroOrcConstants.ORC_BATCH_SIZE, 100000);
         LOG.info("Using ORC batch size: {}", batchSize);
      }

      LOG.info("Classpath: \n{}", System.getProperty("java.class.path"));
      this.avroOrcRecordConverter = new AvroToOrcRecordConverter(batchSize, new Properties(), conf);
      this.avroOrcRecordConverter.initializeWriter(avroSchema, tempFile);
   }

   protected void closeWriter() throws IOException {
      this.avroOrcRecordConverter.closeWriter();
   }

   protected void handleAvroRecord(GenericRecord record) throws IOException {
      this.avroOrcRecordConverter.addAvroRecord(record);
   }
}
