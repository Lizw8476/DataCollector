package com.streamsets.pipeline.stage.destination.mapr;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.List;

public class MapRJsonTargetUpgrader implements StageUpgrader {
   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            upgradeV1ToV2(configs);
            return configs;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }
   }

   private static void upgradeV1ToV2(List configs) {
      configs.add(new Config("mapRJsonConfigBean.setOrReplace", "REPLACE"));
   }
}
