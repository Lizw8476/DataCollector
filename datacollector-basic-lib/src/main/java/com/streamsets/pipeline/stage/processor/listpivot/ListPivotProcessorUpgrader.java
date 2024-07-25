package com.streamsets.pipeline.stage.processor.listpivot;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.List;

public final class ListPivotProcessorUpgrader implements StageUpgrader {
   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            if (toVersion == 3) {
               upgradeV1ToV3(configs);
            }
            break;
         case 2:
            upgradeV2ToV3(configs);
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private static void upgradeV2ToV3(List configs) {
      configs.add(new Config("replaceListField", false));
   }

   private static void upgradeV1ToV3(List configs) {
      upgradeV2ToV3(configs);
   }
}
