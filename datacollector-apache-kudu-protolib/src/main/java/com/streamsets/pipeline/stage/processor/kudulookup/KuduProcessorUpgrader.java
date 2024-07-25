package com.streamsets.pipeline.stage.processor.kudulookup;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.common.MissingValuesBehavior;
import java.util.ArrayList;
import java.util.List;

public class KuduProcessorUpgrader implements StageUpgrader {
   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            upgradeV1ToV2(configs);
            if (toVersion == 2) {
               break;
            }
         case 2:
            upgradeV2ToV3(configs);
            if (toVersion == 3) {
               break;
            }
         case 3:
            upgradeV3ToV4(configs);
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private static void upgradeV1ToV2(List configs) {
      configs.add(new Config("conf.missingLookupBehavior", MissingValuesBehavior.SEND_TO_ERROR));
   }

   private static void upgradeV2ToV3(List configs) {
      configs.add(new Config("conf.adminOperationTimeout", 30000));
      configs.add(new Config("conf.numWorkers", 0));
   }

   private static void upgradeV3ToV4(List configs) {
      List configsToRemove = new ArrayList();
      List configsToAdd = new ArrayList();
      configs.forEach((config) -> {
         if ("conf.adminOperationTimeout".equals(config.getName())) {
            configsToAdd.add(new Config("conf.connection.adminOperationTimeout", config.getValue()));
            configsToRemove.add(config);
         }

         if ("conf.kuduMaster".equals(config.getName())) {
            configsToAdd.add(new Config("conf.connection.kuduMaster", config.getValue()));
            configsToRemove.add(config);
         }

         if ("conf.numWorkers".equals(config.getName())) {
            configsToAdd.add(new Config("conf.connection.numWorkers", config.getValue()));
            configsToRemove.add(config);
         }

         if ("conf.operationTimeout".equals(config.getName())) {
            configsToAdd.add(new Config("conf.connection.operationTimeout", config.getValue()));
            configsToRemove.add(config);
         }

      });
      configs.removeAll(configsToRemove);
      configs.addAll(configsToAdd);
   }
}
