package com.streamsets.pipeline.hadoop;

import com.streamsets.pipeline.ClusterBinding;
import com.streamsets.pipeline.Utils;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Properties;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.io.NullWritable;
import org.apache.hadoop.mapreduce.Job;
import org.apache.hadoop.mapreduce.lib.output.NullOutputFormat;
import org.apache.hadoop.util.GenericOptionsParser;

public class HadoopMapReduceBinding implements ClusterBinding {
   private final String[] args;
   private Properties properties;
   private Job job;
   public static final String MAPREDUCE_JAVA_OPTS = "mapreduce.map.java.opts";
   public static final String MAPREDUCE_MAP_MEMORY_MB = "mapreduce.map.memory.mb";

   public HadoopMapReduceBinding(String[] args) {
      this.args = args;
   }

   public void init() throws Exception {
      Configuration conf = new Configuration();
      GenericOptionsParser parser = new GenericOptionsParser(conf, this.args);
      String[] remainingArgs = parser.getRemainingArgs();
      this.properties = new Properties();
      String source;
      if (remainingArgs.length != 2) {
         List argsList = new ArrayList();
         String[] var16 = remainingArgs;
         int var17 = remainingArgs.length;

         for(int var18 = 0; var18 < var17; ++var18) {
            source = var16[var18];
            argsList.add("'" + source + "'");
         }

         throw new IllegalArgumentException("Error expected properties-file java-opts got: " + argsList);
      } else {
         String propertiesFile = remainingArgs[0];
         String javaOpts = remainingArgs[1];
         InputStream in = new FileInputStream(propertiesFile);

         try {
            this.properties.load(in);
            String dataFormat = Utils.getHdfsDataFormat(this.properties);
            source = this.getClass().getSimpleName();
            Iterator var9 = this.properties.keySet().iterator();

            while(var9.hasNext()) {
               Object key = var9.next();
               String realKey = String.valueOf(key);
               String value = Utils.getPropertyNotNull(this.properties, realKey);
               conf.set(realKey, value, source);
            }

            Integer mapMemoryMb = getMapMemoryMb(javaOpts, conf);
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

            this.job = Job.getInstance(conf, "StreamSets Data Collector: " + this.properties.getProperty("cluster.pipeline.title"));
            this.job.setJarByClass(this.getClass());
            this.job.setNumReduceTasks(0);
            if (!"AVRO".equalsIgnoreCase(dataFormat)) {
               this.job.setOutputKeyClass(NullWritable.class);
            }

            this.job.setMapperClass(PipelineMapper.class);
            this.job.setOutputValueClass(NullWritable.class);
            this.job.setOutputFormatClass(NullOutputFormat.class);
         } catch (Throwable var14) {
            try {
               in.close();
            } catch (Throwable var13) {
               var14.addSuppressed(var13);
            }

            throw var14;
         }

         in.close();
      }
   }

   public static Integer getMapMemoryMb(String javaOpts, Configuration conf) {
      String[] javaOptsArray = javaOpts.split(" ");
      Integer upperLimitMemory = null;
      String[] var4 = javaOptsArray;
      int var5 = javaOptsArray.length;

      for(int var6 = 0; var6 < var5; ++var6) {
         String opts = var4[var6];
         if (opts.contains("-Xmx")) {
            Integer memoryMb = Integer.valueOf(opts.substring(4, opts.length() - 1));
            switch (opts.charAt(opts.length() - 1)) {
               case 'G':
               case 'g':
                  memoryMb = memoryMb * 1024;
                  break;
               case 'K':
               case 'k':
                  memoryMb = memoryMb / 1024;
               case 'M':
               case 'm':
                  break;
               default:
                  memoryMb = Integer.valueOf(opts.substring(4, opts.length())) / 1048576;
            }

            upperLimitMemory = (int)((double)memoryMb * 0.25) + memoryMb;
         }
      }

      if (upperLimitMemory != null) {
         String defaultMapMemoryString = conf.get("mapreduce.map.memory.mb");
         if (defaultMapMemoryString != null) {
            Integer defaultMapMemory = Integer.valueOf(defaultMapMemoryString);
            upperLimitMemory = upperLimitMemory > defaultMapMemory ? upperLimitMemory : defaultMapMemory;
         }
      }

      return upperLimitMemory;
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
