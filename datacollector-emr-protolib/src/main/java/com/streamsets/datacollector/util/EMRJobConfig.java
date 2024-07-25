package com.streamsets.datacollector.util;

import java.util.Properties;

public class EMRJobConfig {
   private static final String STEP_ID = "stepId";
   private static final String JOB_NAME = "jobName";
   private static final String PIPELINE_ID = "pipelineId";
   private static final String UNIQUE_PREFIX = "uniquePrefix";
   private static final String DRIVER_JAR_PATH = "driverJarPath";
   private static final String DRIVER_MAIN_CLASS = "driverMainClass";
   private static final String ARCHIVES = "archives";
   private static final String LIBJARS = "libjars";
   private static final String CLUSTER_ID = "clusterId";
   private static final String JAVA_OPTS = "javaopts";
   private static final String LOG_LEVEL = "logLevel";
   private Properties props;

   public EMRJobConfig(Properties props) {
      this.props = props;
   }

   public String getStepId() {
      return this.props.getProperty("stepId");
   }

   public String getJavaOpts() {
      return this.props.getProperty("javaopts");
   }

   public String getClusterId() {
      return this.props.getProperty("clusterId");
   }

   public String getJobName() {
      return this.props.getProperty("jobName");
   }

   public String getPipelineId() {
      return this.props.getProperty("pipelineId");
   }

   public String getUniquePrefix() {
      return this.props.getProperty("uniquePrefix");
   }

   public String getDriverJarPath() {
      return this.props.getProperty("driverJarPath");
   }

   public String getDriverMainClass() {
      return this.props.getProperty("driverMainClass");
   }

   public String getArchives() {
      return this.props.getProperty("archives");
   }

   public String getLibjars() {
      return this.props.getProperty("libjars");
   }

   public String getLogLevel() {
      return this.props.getProperty("logLevel");
   }
}
