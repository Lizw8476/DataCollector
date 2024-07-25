package com.streamsets.pipeline.spark;

import java.util.Properties;

public class MapRStreaming22BindingFactory extends SparkStreamingBindingFactory {
   public SparkStreamingBinding create(Properties properties) {
      return new MapRStreaming22Binding(properties);
   }
}
