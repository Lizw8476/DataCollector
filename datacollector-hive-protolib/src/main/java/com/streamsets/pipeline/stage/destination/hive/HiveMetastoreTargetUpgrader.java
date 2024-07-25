package com.streamsets.pipeline.stage.destination.hive;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class HiveMetastoreTargetUpgrader implements StageUpgrader {
   private static final String DATA_FORMAT = "conf.dataFormat";

   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            this.upgradeV1ToV2(configs);
            return configs;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }
   }

   private void upgradeV1ToV2(List configs) {
      List configsToRemove = new ArrayList();
      Iterator var3 = configs.iterator();

      while(var3.hasNext()) {
         Config config = (Config)var3.next();
         if (config.getName().equals("conf.dataFormat")) {
            configsToRemove.add(config);
         }
      }

      configs.removeAll(configsToRemove);
   }
}
