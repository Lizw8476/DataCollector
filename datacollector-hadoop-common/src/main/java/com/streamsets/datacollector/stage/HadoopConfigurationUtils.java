package com.streamsets.datacollector.stage;

import org.apache.hadoop.conf.Configuration;

public class HadoopConfigurationUtils {
   private static final String HADOOP_SUBJECT_TREAT_EXTERNAL = "hadoop.treat.subject.external";

   public static void configureHadoopTreatSubjectExternal(Configuration conf) {
      conf.setBoolean("hadoop.treat.subject.external", true);
   }
}
