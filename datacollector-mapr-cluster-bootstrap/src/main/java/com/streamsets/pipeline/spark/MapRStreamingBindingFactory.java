package com.streamsets.pipeline.spark;

import java.util.Properties;

public class MapRStreamingBindingFactory extends SparkStreamingBindingFactory {
   public SparkStreamingBinding create(Properties properties) {
      return new MapRStreamingBinding(properties);
   }
}
