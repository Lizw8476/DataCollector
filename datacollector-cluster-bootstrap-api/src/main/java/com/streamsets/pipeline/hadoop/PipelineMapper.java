package com.streamsets.pipeline.hadoop;

import com.streamsets.pipeline.BootstrapCluster;
import com.streamsets.pipeline.Utils;
import com.streamsets.pipeline.impl.ClusterFunction;
import com.streamsets.pipeline.impl.Pair;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import org.apache.avro.file.DataFileWriter;
import org.apache.avro.generic.GenericDatumWriter;
import org.apache.avro.generic.GenericRecord;
import org.apache.avro.mapred.AvroKey;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.mapreduce.InputSplit;
import org.apache.hadoop.mapreduce.Mapper;
import org.apache.hadoop.mapreduce.lib.input.FileSplit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PipelineMapper extends Mapper {
   private static final Logger LOG = LoggerFactory.getLogger(PipelineMapper.class);

   protected void setup(Mapper.Context context) throws IOException, InterruptedException {
      throw new UnsupportedOperationException();
   }

   protected void map(Object key, Object value, Mapper.Context context) throws IOException, InterruptedException {
      throw new UnsupportedOperationException();
   }

   protected void cleanup(Mapper.Context context) throws IOException, InterruptedException {
      throw new UnsupportedOperationException();
   }

   public void run(Mapper.Context context) throws IOException, InterruptedException {
      Integer id = context.getTaskAttemptID().getTaskID().getId();

      Properties properties;
      ClusterFunction clusterFunction;
      try {
         properties = BootstrapCluster.getProperties();
         NumberFormat numberFormat = NumberFormat.getInstance();
         numberFormat.setMinimumIntegerDigits(6);
         numberFormat.setGroupingUsed(false);
         String sdcId = numberFormat.format(id);
         clusterFunction = (ClusterFunction)BootstrapCluster.getClusterFunction(sdcId);
      } catch (Exception var25) {
         if (var25 instanceof RuntimeException) {
            throw (RuntimeException)var25;
         }

         if (var25 instanceof IOException) {
            throw (IOException)var25;
         }

         if (var25 instanceof InterruptedException) {
            throw (InterruptedException)var25;
         }

         throw new RuntimeException("Error initializing: " + var25, var25);
      }

      InputSplit inputSplit = context.getInputSplit();
      if (inputSplit instanceof FileSplit) {
         FileSplit fileSplit = (FileSplit)inputSplit;
         long splitLength = fileSplit.getLength();
         if (splitLength == 0L) {
            LOG.info("Not processing as length of split is 0");
         } else {
            LOG.debug("Length of split is {}", splitLength);
            String header = null;
            String file = fileSplit.getPath() + "::" + fileSplit.getStart();
            boolean isAvro;
            if ("DELIMITED".equals(Utils.getHdfsDataFormat(properties)) && "WITH_HEADER".equals(Utils.getHdfsCsvHeader(properties))) {
               if (fileSplit.getStart() == 0L) {
                  isAvro = context.nextKeyValue();
                  if (isAvro) {
                     header = String.valueOf(context.getCurrentValue());
                  }
               } else {
                  header = getHeaderFromFile(context.getConfiguration(), fileSplit.getPath());
               }

               LOG.info("Header in file {} for start offset {}:{}", new Object[]{fileSplit.getPath(), fileSplit.getStart(), header});
            }

            isAvro = "AVRO".equalsIgnoreCase(Utils.getHdfsDataFormat(properties));
            int batchSize = Utils.getHdfsMaxBatchSize(properties);
            boolean errorOccurred = true;

            try {
               boolean hasNext = context.nextKeyValue();
               int count = 0;

               while(hasNext) {
                  List batch = new ArrayList();
                  if (header != null) {
                     batch.add(new Pair(header, null));
                     ++batchSize;
                  }

                  for(; hasNext && batch.size() < batchSize; hasNext = context.nextKeyValue()) {
                     if (isAvro) {
                        GenericRecord avroMessageWrapper = (GenericRecord)((AvroKey)context.getCurrentKey()).datum();
                        batch.add(new Pair(file + "::" + count, getBytesFromAvroRecord(avroMessageWrapper)));
                        ++count;
                     } else {
                        batch.add(new Pair(file + context.getCurrentKey(), String.valueOf(context.getCurrentValue())));
                     }
                  }

                  clusterFunction.startBatch(batch);
               }

               errorOccurred = false;
            } catch (Exception var27) {
               String msg = "Error invoking map function: " + var27;
               LOG.error(msg, var27);
               throw new RuntimeException(msg, var27);
            } finally {
               try {
                  clusterFunction.shutdown();
               } catch (Throwable var26) {
                  LOG.warn("Error on destroy: {}", var26, var26);
                  if (!errorOccurred) {
                     if (var26 instanceof RuntimeException) {
                        throw (RuntimeException)var26;
                     }

                     if (var26 instanceof Error) {
                        throw (Error)var26;
                     }

                     throw new RuntimeException(var26);
                  }
               }

            }
         }
      } else {
         throw new IllegalStateException("Unsupported InputSplit: " + inputSplit.getClass().getName());
      }
   }

   private static byte[] getBytesFromAvroRecord(GenericRecord genericRecord) throws IOException {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      DataFileWriter dataFileWriter = new DataFileWriter(new GenericDatumWriter());

      try {
         dataFileWriter.create(genericRecord.getSchema(), out);
         dataFileWriter.append(genericRecord);
      } catch (Throwable var6) {
         try {
            dataFileWriter.close();
         } catch (Throwable var5) {
            var6.addSuppressed(var5);
         }

         throw var6;
      }

      dataFileWriter.close();
      return out.toByteArray();
   }

   private static String getHeaderFromFile(Configuration hadoopConf, Path path) throws IOException {
      FileSystem fs = FileSystem.newInstance(hadoopConf);

      String header;
      try {
         BufferedReader br = new BufferedReader(new InputStreamReader(fs.open(path), StandardCharsets.UTF_8));

         try {
            header = br.readLine();
         } catch (Throwable var9) {
            try {
               br.close();
            } catch (Throwable var8) {
               var9.addSuppressed(var8);
            }

            throw var9;
         }

         br.close();
      } catch (Throwable var10) {
         if (fs != null) {
            try {
               fs.close();
            } catch (Throwable var7) {
               var10.addSuppressed(var7);
            }
         }

         throw var10;
      }

      if (fs != null) {
         fs.close();
      }

      return header;
   }
}
