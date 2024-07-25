package com.streamsets.pipeline;

import com.streamsets.pipeline.spark.SparkStreamingBinding;
import com.streamsets.pipeline.spark.SparkStreamingBindingFactory;
import java.util.Date;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BootstrapClusterStreaming {
   private static final Logger LOG = LoggerFactory.getLogger(BootstrapClusterStreaming.class);

   private BootstrapClusterStreaming() {
   }

   public static void main(String[] args) throws Exception {
      SparkStreamingBinding binding = null;

      try {
         binding = SparkStreamingBindingFactory.build(BootstrapCluster.getProperties());
         binding.init();
         BootstrapCluster.createTransformers(binding.getStreamingContext().sparkContext(), binding.getSparkSession());
         binding.startContext();
         binding.awaitTermination();
      } catch (Throwable var11) {
         String msg = "Error trying to invoke BootstrapClusterStreaming.main: " + var11;
         System.err.println(new Date() + ": " + msg);
         var11.printStackTrace(System.err);
         LOG.error(msg, var11);
         throw new IllegalStateException(msg, var11);
      } finally {
         try {
            if (binding != null) {
               binding.close();
            }
         } catch (Exception var10) {
            LOG.warn("Error on binding close: " + var10, var10);
         }

      }

   }
}
