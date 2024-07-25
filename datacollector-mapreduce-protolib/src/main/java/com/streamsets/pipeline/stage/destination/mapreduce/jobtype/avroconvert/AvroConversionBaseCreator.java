package com.streamsets.pipeline.stage.destination.mapreduce.jobtype.avroconvert;

import java.util.concurrent.Callable;
import org.apache.hadoop.conf.Configurable;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.io.NullWritable;
import org.apache.hadoop.mapreduce.Job;
import org.apache.hadoop.mapreduce.lib.output.NullOutputFormat;

public abstract class AvroConversionBaseCreator implements Configurable, Callable {
   private Configuration conf;

   public void setConf(Configuration configuration) {
      this.conf = configuration;
   }

   public Configuration getConf() {
      return this.conf;
   }

   protected abstract void addNecessaryJarsToJob(Configuration var1);

   protected abstract Class getInputFormatClass();

   protected abstract Class getMapperClass();

   public Job call() throws Exception {
      this.conf.set("mapreduce.map.speculative", "false");
      this.conf.set("mapreduce.map.maxattempts", "1");
      this.conf.set("mapreduce.job.user.classpath.first", "true");
      this.conf.set("mapreduce.task.classpath.user.precedence", "true");
      this.conf.set("mapreduce.task.classpath.first", "true");
      this.addNecessaryJarsToJob(this.conf);
      Job job = Job.getInstance(this.conf);
      job.setInputFormatClass(this.getInputFormatClass());
      job.setOutputFormatClass(NullOutputFormat.class);
      job.setMapperClass(this.getMapperClass());
      job.setOutputKeyClass(NullWritable.class);
      job.setOutputValueClass(NullWritable.class);
      job.setNumReduceTasks(0);
      job.setJarByClass(this.getClass());
      return job;
   }
}
