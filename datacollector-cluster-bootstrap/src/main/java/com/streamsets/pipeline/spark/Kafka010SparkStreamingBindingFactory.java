package com.streamsets.pipeline.spark;

import java.util.Properties;

public class Kafka010SparkStreamingBindingFactory extends SparkStreamingBindingFactory {
   public SparkStreamingBinding create(Properties properties) {
      return new Kafka010SparkStreamingBinding(properties);
   }
}
