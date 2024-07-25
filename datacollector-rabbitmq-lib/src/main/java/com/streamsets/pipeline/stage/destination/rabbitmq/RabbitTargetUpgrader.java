package com.streamsets.pipeline.stage.destination.rabbitmq;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.upgrade.DataFormatUpgradeHelper;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class RabbitTargetUpgrader implements StageUpgrader {
   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            upgradeV1toV2(configs);
            if (toVersion == 2) {
               break;
            }
         case 2:
            upgradeV2toV3(configs);
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private static void upgradeV1toV2(List configs) {
      DataFormatUpgradeHelper.upgradeAvroGeneratorWithSchemaRegistrySupport(configs);
   }

   private static void upgradeV2toV3(List configs) {
      List configsToAdd = new ArrayList();
      Iterator var2 = configs.iterator();

      while(var2.hasNext()) {
         Config cfg = (Config)var2.next();
         if (cfg.getName().equals("conf.basicPropertiesConfig.setAMQPMessageProperties")) {
            configsToAdd.add(new Config("conf.basicPropertiesConfig.setExpiration", cfg.getValue()));
            break;
         }
      }

      configs.addAll(configsToAdd);
   }
}
