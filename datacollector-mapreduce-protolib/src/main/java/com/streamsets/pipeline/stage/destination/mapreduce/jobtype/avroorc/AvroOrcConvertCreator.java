package com.streamsets.pipeline.stage.destination.mapreduce.jobtype.avroorc;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.lib.util.AvroTypeUtilInterface;
import com.streamsets.pipeline.lib.util.avroorc.AvroToOrcRecordConverter;
import com.streamsets.pipeline.lib.util.avroorc.AvroToOrcSchemaConverter;
import com.streamsets.pipeline.stage.destination.mapreduce.MapreduceUtils;
import com.streamsets.pipeline.stage.destination.mapreduce.jobtype.avroconvert.AvroConversionBaseCreator;
import com.streamsets.pipeline.stage.destination.mapreduce.jobtype.avroconvert.AvroConversionInputFormat;
import io.airlift.compress.Decompressor;
import org.apache.hadoop.conf.Configuration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AvroOrcConvertCreator extends AvroConversionBaseCreator {
   private static final Logger LOG = LoggerFactory.getLogger(AvroOrcConvertCreator.class);

   protected void addNecessaryJarsToJob(Configuration conf) {
      MapreduceUtils.addJarsToJob(conf, AvroToOrcRecordConverter.class, AvroToOrcSchemaConverter.class, AvroTypeUtilInterface.class, Logger.class, Decompressor.class, ErrorCode.class);
      MapreduceUtils.addJarsToJob(conf, true, "hive-storage-api", "orc-core", "avro");
   }

   protected Class getInputFormatClass() {
      return AvroConversionInputFormat.class;
   }

   protected Class getMapperClass() {
      return AvroOrcConvertMapper.class;
   }
}
