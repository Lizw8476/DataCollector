package com.streamsets.pipeline.spark;

import org.apache.spark.sql.SparkSession;
import org.apache.spark.streaming.api.java.JavaStreamingContext;

public interface JavaStreamingContextFactory {
   JavaStreamingContext create();

   SparkSession getSparkSession();
}
