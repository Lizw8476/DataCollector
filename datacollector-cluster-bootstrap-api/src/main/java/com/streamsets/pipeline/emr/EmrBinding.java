package com.streamsets.pipeline.emr;

import com.streamsets.pipeline.ClusterBinding;
import com.streamsets.pipeline.Utils;
import com.streamsets.pipeline.hadoop.HadoopMapReduceBinding;
import com.streamsets.pipeline.hadoop.PipelineMapper;
import java.io.InputStream;
import java.net.URI;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Properties;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.NullWritable;
import org.apache.hadoop.mapreduce.Job;
import org.apache.hadoop.mapreduce.lib.output.NullOutputFormat;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EmrBinding implements ClusterBinding {
   private static final Logger LOG = LoggerFactory.getLogger(EmrBinding.class);
   private final String[] args;
   private Properties properties;
   private Job job;
   private static final String TEXTINPUTFORMAT_RECORD_DELIMITER = "textinputformat.record.delimiter";
   private static final List overriddenConfs = Arrays.asList("textinputformat.record.delimiter", "mapreduce.input.fileinputformat.inputdir", "mapreduce.input.fileinputformat.input.dir.recursive", "fs.defaultFS");

   public EmrBinding(String[] args) {
      this.args = args;
   }

   public void init() throws Exception {
      Configuration conf = new Configuration();
      LOG.info("Arg 0: {}, Arg 1: {}, Arg 2: {}, Arg 3: {}, Arg 4: {}", new Object[]{this.args[0], this.args[1], this.args[2], this.args[3], this.args[4]});
      InputStream in = this.getClass().getClassLoader().getResourceAsStream("cluster_sdc.properties");

      try {
         this.properties = new Properties();
         this.properties.load(in);
         String dataFormat = Utils.getHdfsDataFormat(this.properties);
         Iterator var4 = this.properties.keySet().iterator();

         String libJar;
         while(var4.hasNext()) {
            Object key = var4.next();
            String realKey = String.valueOf(key);
            if (overriddenConfs.contains(realKey)) {
               libJar = Utils.getPropertyNotNull(this.properties, realKey);
               conf.set(realKey, libJar);
            }
         }

         String javaOpts = this.args[3];
         Integer mapMemoryMb = HadoopMapReduceBinding.getMapMemoryMb(javaOpts, conf);
         if (mapMemoryMb != null) {
            conf.set("mapreduce.map.memory.mb", String.valueOf(mapMemoryMb));
         }

         conf.set("mapreduce.map.java.opts", javaOpts);
         conf.setBoolean("mapreduce.map.speculative", false);
         conf.setBoolean("mapreduce.reduce.speculative", false);
         if ("AVRO".equalsIgnoreCase(dataFormat)) {
            conf.set("mapreduce.job.inputformat.class", "org.apache.avro.mapreduce.AvroKeyInputFormat");
            conf.set("mapreduce.map.output.key.class", "org.apache.avro.mapred.AvroKey");
         }

         conf.set("mapreduce.map.log.level", this.args[4]);
         this.job = Job.getInstance(conf, "StreamSets Data Collector: " + this.properties.getProperty("cluster.pipeline.title") + "::" + this.args[2]);
         Iterator var12 = Arrays.asList(this.args[0].split("\\s*,\\s*")).iterator();

         while(var12.hasNext()) {
            libJar = (String)var12.next();
            this.job.addCacheArchive(new URI(libJar));
         }

         var12 = Arrays.asList(this.args[1].split("\\s*,\\s*")).iterator();

         while(var12.hasNext()) {
            libJar = (String)var12.next();
            this.job.addFileToClassPath(new Path(libJar));
         }

         this.job.setJarByClass(this.getClass());
         this.job.setNumReduceTasks(0);
         if (!"AVRO".equalsIgnoreCase(dataFormat)) {
            this.job.setOutputKeyClass(NullWritable.class);
         }

         this.job.setMapperClass(PipelineMapper.class);
         this.job.setOutputValueClass(NullWritable.class);
         this.job.setOutputFormatClass(NullOutputFormat.class);
      } catch (Throwable var9) {
         if (in != null) {
            try {
               in.close();
            } catch (Throwable var8) {
               var9.addSuppressed(var8);
            }
         }

         throw var9;
      }

      if (in != null) {
         in.close();
      }

   }

   public void awaitTermination() throws Exception {
      this.job.waitForCompletion(true);
   }

   public void close() throws Exception {
      if (this.job != null) {
         this.job.killJob();
      }

   }
}
