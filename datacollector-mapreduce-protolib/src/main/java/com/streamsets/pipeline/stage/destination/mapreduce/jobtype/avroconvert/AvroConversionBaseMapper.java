package com.streamsets.pipeline.stage.destination.mapreduce.jobtype.avroconvert;

import java.io.IOException;
import org.apache.avro.Schema;
import org.apache.avro.file.DataFileReader;
import org.apache.avro.file.FileReader;
import org.apache.avro.file.SeekableInput;
import org.apache.avro.generic.GenericDatumReader;
import org.apache.avro.generic.GenericRecord;
import org.apache.avro.io.DatumReader;
import org.apache.avro.mapred.FsInput;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.mapreduce.Mapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class AvroConversionBaseMapper extends Mapper {
   private static final Logger LOG = LoggerFactory.getLogger(AvroConversionBaseMapper.class);

   protected boolean propertyDefined(Configuration conf, String propertyName) {
      String prop = conf.get(propertyName);
      return prop != null && !prop.isEmpty() && !prop.equals("-1");
   }

   protected abstract String getTempFilePrefix();

   protected abstract String getOutputFileSuffix();

   protected abstract void closeWriter() throws IOException;

   protected abstract void handleAvroRecord(GenericRecord var1) throws IOException;

   protected abstract void initializeWriter(Path var1, Schema var2, Configuration var3, Mapper.Context var4) throws IOException;

   protected void map(String input, String output, Mapper.Context context) throws IOException, InterruptedException {
      FileSystem fs = FileSystem.get(context.getConfiguration());
      Configuration conf = context.getConfiguration();
      LOG.info("Converting input file: {}", input);
      LOG.info("Output directory: {}", output);
      Path inputPath = new Path(input);
      Path outputDir = new Path(output);
      fs.mkdirs(outputDir);
      Path tempFile = new Path(outputDir, this.getTempFilePrefix() + inputPath.getName());
      if (fs.exists(tempFile)) {
         if (!conf.getBoolean(AvroConversionCommonConstants.OVERWRITE_TMP_FILE, false)) {
            throw new IOException("Temporary file " + tempFile + " already exists.");
         }

         fs.delete(tempFile, true);
      }

      LOG.info("Using temp file: {}", tempFile);
      String outputFileName = inputPath.getName().replaceAll("\\.avro$", "") + this.getOutputFileSuffix();
      Path finalFile = new Path(outputDir, outputFileName);
      LOG.info("Final path will be: {}", finalFile);
      SeekableInput seekableInput = new FsInput(inputPath, conf);
      DatumReader reader = new GenericDatumReader();
      FileReader fileReader = DataFileReader.openReader(seekableInput, reader);
      Schema avroSchema = fileReader.getSchema();
      this.initializeWriter(tempFile, avroSchema, conf, context);
      LOG.info("Started reading input file");
      long recordCount = 0L;

      try {
         while(fileReader.hasNext()) {
            GenericRecord record = (GenericRecord)fileReader.next();
            this.handleAvroRecord(record);
            context.getCounter(AvroConversionBaseMapper.Counters.PROCESSED_RECORDS).increment(1L);
            ++recordCount;
         }
      } catch (Exception var19) {
         String message = String.format("Exception at offset %d (record %d): %s", fileReader.tell(), recordCount, var19.toString());
         throw new IOException(message, var19);
      }

      LOG.info("Done reading input file");
      this.closeWriter();
      LOG.info("Moving temporary file {} to final destination {}", tempFile, finalFile);
      fs.rename(tempFile, finalFile);
      if (!context.getConfiguration().getBoolean(AvroConversionCommonConstants.KEEP_INPUT_FILE, false)) {
         LOG.info("Removing input file", inputPath);
         fs.delete(inputPath, true);
      }

      LOG.info("Done converting input file into output directory {}", output);
   }

   public static enum Counters {
      PROCESSED_RECORDS;

      // $FF: synthetic method
      private static Counters[] $values() {
         return new Counters[]{PROCESSED_RECORDS};
      }
   }
}
