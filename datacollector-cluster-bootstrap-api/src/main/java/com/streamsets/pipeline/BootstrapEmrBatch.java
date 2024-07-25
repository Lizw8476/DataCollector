package com.streamsets.pipeline;

import com.streamsets.pipeline.emr.EmrBinding;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BootstrapEmrBatch {
   private static final Logger LOG = LoggerFactory.getLogger(BootstrapEmrBatch.class);

   private BootstrapEmrBatch() {
   }

   public static void main(String[] args) throws Exception {
      EmrBinding binding = null;

      try {
         binding = new EmrBinding(args);
         binding.init();
         binding.awaitTermination();
      } catch (Exception var11) {
         String msg = "Error trying to invoke BootstrapEmrBatch.main: " + var11;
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
