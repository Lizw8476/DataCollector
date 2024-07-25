package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Iterator;
import java.util.List;

public class PostgresCDCSourceUpgrader implements StageUpgrader {
   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            configs.add(new Config("postgresCDCConfigBean.maxBatchWaitTime", 15000));
            if (toVersion == 2) {
               break;
            }
         case 2:
            configs.add(new Config("postgresCDCConfigBean.generatorQueueMaxSize", this.getMaxBatchSize(configs) * 5));
            configs.add(new Config("postgresCDCConfigBean.statusInterval", 30));
            if (toVersion != 3) {
               throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
            }
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private int getMaxBatchSize(List configs) {
      Iterator var2 = configs.iterator();

      Config config;
      do {
         if (!var2.hasNext()) {
            return 1000;
         }

         config = (Config)var2.next();
      } while(!config.getName().equals("postgresCDCConfigBean.baseConfigBean.maxBatchSize"));

      return (Integer)config.getValue();
   }
}
