package com.streamsets.pipeline.spark;

import com.streamsets.pipeline.Utils;
import java.util.Iterator;
import java.util.Properties;
import java.util.ServiceLoader;

public abstract class SparkStreamingBindingFactory {
   private static SparkStreamingBindingFactory bindingFactory;
   private static ServiceLoader factoryLoader = ServiceLoader.load(SparkStreamingBindingFactory.class);

   public static SparkStreamingBinding build(Properties properties) {
      return bindingFactory.create(properties);
   }

   public abstract SparkStreamingBinding create(Properties var1);

   static {
      int serviceCount = 0;

      for(Iterator var1 = factoryLoader.iterator(); var1.hasNext(); ++serviceCount) {
         SparkStreamingBindingFactory factory = (SparkStreamingBindingFactory)var1.next();
         bindingFactory = factory;
      }

      if (serviceCount != 1) {
         throw new RuntimeException(Utils.format("Unexpected number of SparkStreamingFactoryBean: {} instead of 1", serviceCount));
      }
   }
}
