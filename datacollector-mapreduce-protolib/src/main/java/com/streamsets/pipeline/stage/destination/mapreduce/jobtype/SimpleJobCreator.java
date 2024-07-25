package com.streamsets.pipeline.stage.destination.mapreduce.jobtype;

import java.util.concurrent.Callable;
import org.apache.hadoop.conf.Configurable;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.mapreduce.Job;

public class SimpleJobCreator implements Configurable, Callable {
   Configuration conf;

   public void setConf(Configuration configuration) {
      this.conf = configuration;
   }

   public Configuration getConf() {
      return this.conf;
   }

   public Job call() throws Exception {
      return Job.getInstance(this.conf);
   }
}
