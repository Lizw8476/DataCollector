package com.streamsets.pipeline.stage.kinetica.util;

import com.gpudb.GPUdb;
import com.gpudb.GPUdbBase;
import com.gpudb.GPUdbException;
import com.gpudb.protocol.ShowSystemStatusResponse;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.kinetica.KineticaConfigBean;
import java.util.HashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KineticaConnectionUtils {
   private static final Logger LOG = LoggerFactory.getLogger(KineticaConnectionUtils.class);

   public GPUdb getGPUdb(KineticaConfigBean conf) throws GPUdbException, StageException {
      GPUdbBase.Options gpudbOptions = new GPUdbBase.Options();
      if (conf.transportCompressionEnabled) {
         gpudbOptions.setUseSnappy(true);
      } else {
         gpudbOptions.setUseSnappy(false);
      }

      if (conf.username != null && conf.password != null) {
         gpudbOptions.setUsername(conf.username.get());
         gpudbOptions.setPassword(conf.password.get());
      }

      GPUdb gpudb = new GPUdb(conf.url, gpudbOptions);
      ShowSystemStatusResponse sssr = gpudb.showSystemStatus(new HashMap());
      LOG.info("Attempting connection to Kinetica at " + conf.url + "...");
      if (sssr != null && sssr.getStatusMap() != null && sssr.getStatusMap().size() != 0) {
         LOG.info("Connection is good!");
         if (conf.transportCompressionEnabled) {
            LOG.info("Transport Compression is enabled");
         } else {
            LOG.info("Transport Compression is not enabled");
         }

         return gpudb;
      } else {
         throw new GPUdbException("Error connecting to Kinetica");
      }
   }
}
