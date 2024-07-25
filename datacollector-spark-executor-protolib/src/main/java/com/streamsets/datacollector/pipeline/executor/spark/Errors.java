package com.streamsets.datacollector.pipeline.executor.spark;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   SPARK_EXEC_00("Application Launch failed due to exception: '{}'"),
   SPARK_EXEC_01("SPARK_HOME is not set. Please set SPARK_HOME environment variable or this configuration parameter"),
   SPARK_EXEC_02("JAVA_HOME is not set. Please set JAVA_HOME environment variable or this configuration parameter"),
   SPARK_EXEC_03("'{}' is not a valid memory string. Valid memory strings are an integer followed by 'g', 'G', 'm', 'M', 'k' or 'K'. Example: 4048m"),
   SPARK_EXEC_04("File: '{}' does not exist, or cannot be read by this user"),
   SPARK_EXEC_05("Keytab is required when principal is specified"),
   SPARK_EXEC_06("Interrupted while waiting for job to complete"),
   SPARK_EXEC_07("System JAVA_HOME: '{}' does not exist, or cannot be read by this user"),
   SPARK_EXEC_08("System SPARK_HOME: '{}' does not exist, or cannot be read by this user"),
   SPARK_EXEC_09("Value expected for key: '{}'"),
   SPARK_EXEC_10("Key expected for value: '{}'"),
   SPARK_EXEC_11("Job with ID: '{}' does not exist"),
   SPARK_EXEC_12("Base URL is invalid"),
   SPARK_EXEC_13("Error while requesting job listing"),
   SPARK_EXEC_14("Incorrect job type for job ID: '{}'. Expected: '{}', found: '{}'"),
   SPARK_EXEC_15("Invalid credentials"),
   SPARK_EXEC_16("Running Job with ID: '{}' failed with error: '{}'");

   private final String msg;

   private Errors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static Errors[] $values() {
      return new Errors[]{SPARK_EXEC_00, SPARK_EXEC_01, SPARK_EXEC_02, SPARK_EXEC_03, SPARK_EXEC_04, SPARK_EXEC_05, SPARK_EXEC_06, SPARK_EXEC_07, SPARK_EXEC_08, SPARK_EXEC_09, SPARK_EXEC_10, SPARK_EXEC_11, SPARK_EXEC_12, SPARK_EXEC_13, SPARK_EXEC_14, SPARK_EXEC_15, SPARK_EXEC_16};
   }
}
