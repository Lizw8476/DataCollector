package com.streamsets.pipeline;

import com.streamsets.pipeline.hadoop.HadoopMapReduceBinding;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BootstrapClusterBatch {
   private static final Logger LOG = LoggerFactory.getLogger(BootstrapClusterBatch.class);

   private BootstrapClusterBatch() {
   }

   public static void main(String[] args) throws Exception {
      HadoopMapReduceBinding binding = null;

      try {
         binding = new HadoopMapReduceBinding(args);
         binding.init();
         binding.awaitTermination();
      } catch (Exception var11) {
         String msg = "Error trying to invoke BootstrapClusterBatch.main: " + var11;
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
