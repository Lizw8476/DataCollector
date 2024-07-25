package com.streamsets.pipeline.spark.api;

import org.apache.spark.api.java.JavaPairRDD;
import org.apache.spark.api.java.JavaRDD;

public class TransformResult {
   private final JavaRDD result;
   private final JavaPairRDD errors;

   public TransformResult(JavaRDD result, JavaPairRDD errors) {
      this.result = result;
      this.errors = errors;
   }

   public JavaRDD getResult() {
      return this.result;
   }

   public JavaPairRDD getErrors() {
      return this.errors;
   }
}
