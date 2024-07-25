package com.streamsets.pipeline.stage.processor.spark;

import com.streamsets.pipeline.api.ErrorCode;

public enum Errors implements ErrorCode {
   SPARK_00("Specified class: '{}' does not implement SparkTransformer interface"),
   SPARK_01("Specified class: '{}' was not found in classpath"),
   SPARK_02("Instantiating SparkTransformer class: '{}' with error: '{}'"),
   SPARK_03("Error accessing Streamsets directories"),
   SPARK_04("{}"),
   SPARK_05("Init method for SparkTransformer class: '{}' failed with error: '{}'"),
   SPARK_06("Error while transforming batch: {}"),
   SPARK_07("Spark job failed with error: {}"),
   SPARK_08("Parallelism must be >= 1");

   private final String message;

   private Errors(String message) {
      this.message = message;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.message;
   }

   // $FF: synthetic method
   private static Errors[] $values() {
      return new Errors[]{SPARK_00, SPARK_01, SPARK_02, SPARK_03, SPARK_04, SPARK_05, SPARK_06, SPARK_07, SPARK_08};
   }
}
