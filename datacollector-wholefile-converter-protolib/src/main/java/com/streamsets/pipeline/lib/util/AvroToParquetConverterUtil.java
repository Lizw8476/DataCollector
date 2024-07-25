package com.streamsets.pipeline.lib.util;

import com.streamsets.pipeline.lib.converter.AvroParquetConstants;
import java.io.IOException;
import org.apache.avro.Schema;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.Path;
import org.apache.parquet.SemanticVersion;
import org.apache.parquet.avro.AvroParquetWriter;
import org.apache.parquet.hadoop.ParquetWriter;
import org.apache.parquet.hadoop.metadata.CompressionCodecName;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AvroToParquetConverterUtil {
   private static final Logger LOG = LoggerFactory.getLogger(AvroToParquetConverterUtil.class);

   private AvroToParquetConverterUtil() {
   }

   public static ParquetWriter.Builder initializeWriter(Path tempFile, Schema avroSchema, Configuration conf) throws IOException {
      LOG.info("Detected Parquet version: parquet-mr version 1.9.0 (build 38262e2c80015d0935dad20f8e18f2d6f9fbd03c)");
      ParquetWriter.Builder builder = getParquetWriterBuilder(tempFile, avroSchema, conf);
      if (propertyDefined(conf, AvroParquetConstants.COMPRESSION_CODEC_NAME)) {
         String codec = conf.get(AvroParquetConstants.COMPRESSION_CODEC_NAME);
         LOG.info("Using compression codec: {}", codec);
         builder.withCompressionCodec(CompressionCodecName.fromConf(codec));
      }

      int size;
      if (propertyDefined(conf, AvroParquetConstants.ROW_GROUP_SIZE)) {
         size = conf.getInt(AvroParquetConstants.ROW_GROUP_SIZE, -1);
         LOG.info("Using row group size: {}", size);
         builder.withRowGroupSize(size);
      }

      if (propertyDefined(conf, AvroParquetConstants.PAGE_SIZE)) {
         size = conf.getInt(AvroParquetConstants.PAGE_SIZE, -1);
         LOG.info("Using page size: {}", size);
         builder.withPageSize(size);
      }

      if (propertyDefined(conf, AvroParquetConstants.DICTIONARY_PAGE_SIZE)) {
         size = conf.getInt(AvroParquetConstants.DICTIONARY_PAGE_SIZE, -1);
         LOG.info("Using dictionary page size: {}", size);
         builder.withDictionaryPageSize(size);
      }

      if (propertyDefined(conf, AvroParquetConstants.MAX_PADDING_SIZE)) {
         size = conf.getInt(AvroParquetConstants.MAX_PADDING_SIZE, -1);
         LOG.info("Using max padding size: {}", size);
         builder.withMaxPaddingSize(size);
      }

      return builder;
   }

   private static ParquetWriter.Builder getParquetWriterBuilder(Path tempFile, Schema avroSchema, Configuration conf) {
      ParquetWriter.Builder builder = null;

      try {
         SemanticVersion parquetVersion = SemanticVersion.parse("1.9.0");
         if (parquetVersion.major <= 1 && (parquetVersion.major != 1 || parquetVersion.minor < 9)) {
            LOG.debug("Creating AvroParquetWriterBuilder");
            builder = (new AvroParquetWriterBuilder(tempFile)).withSchema(avroSchema);
         } else if (parquetVersion.major == 1 && parquetVersion.minor >= 9) {
            LOG.debug("Creating AvroParquetWriterBuilder190Int96");
            if (propertyDefined(conf, AvroParquetConstants.TIMEZONE)) {
               String timeZoneId = conf.get(AvroParquetConstants.TIMEZONE);
               builder = (new AvroParquetWriterBuilder190Int96(tempFile, timeZoneId)).withSchema(avroSchema);
            } else {
               builder = (new AvroParquetWriterBuilder190Int96(tempFile)).withSchema(avroSchema);
            }
         } else {
            LOG.debug("Creating AvroParquetWriter.builder");
            builder = AvroParquetWriter.builder(tempFile).withSchema(avroSchema);
         }
      } catch (SemanticVersion.SemanticVersionParseException var6) {
         LOG.warn("Can't parse parquet version string: 1.9.0", var6);
         builder = (new AvroParquetWriterBuilder(tempFile)).withSchema(avroSchema);
      }

      return (ParquetWriter.Builder)builder;
   }

   private static boolean propertyDefined(Configuration conf, String propertyName) {
      String prop = conf.get(propertyName);
      return prop != null && !prop.isEmpty() && !prop.equals("-1");
   }
}
