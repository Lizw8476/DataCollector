package com.streamsets.pipeline.spark.api;

import java.util.List;
import org.apache.spark.api.java.JavaRDD;
import org.apache.spark.api.java.JavaSparkContext;
import org.apache.spark.sql.SparkSession;

public abstract class SparkTransformer {
   public void init(JavaSparkContext context, List parameters) {
   }

   public void init(SparkSession session, List parameters) {
   }

   public abstract TransformResult transform(JavaRDD var1);

   public void destroy() {
   }
}
