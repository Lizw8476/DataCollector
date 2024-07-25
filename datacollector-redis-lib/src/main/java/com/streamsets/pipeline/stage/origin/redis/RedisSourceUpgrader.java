package com.streamsets.pipeline.stage.origin.redis;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.upgrade.DataFormatUpgradeHelper;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class RedisSourceUpgrader implements StageUpgrader {
   private static final String DATA_FORMAT_CONFIG = "redisOriginConfigBean.advancedConfig.";
   private final List configsToRemove = new ArrayList();
   private final List configsToAdd = new ArrayList();

   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            this.upgradeV1toV2(configs);
            if (toVersion == 2) {
               break;
            }
         case 2:
            this.upgradeV2toV3(configs);
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private void upgradeV1toV2(List configs) {
      Iterator var2 = configs.iterator();

      while(var2.hasNext()) {
         Config config = (Config)var2.next();
         switch (config.getName()) {
            case "redisOriginConfigBean.readStrategy":
            case "redisOriginConfigBean.queueName":
            case "redisOriginConfigBean.advancedConfig.keysPattern":
            case "redisOriginConfigBean.advancedConfig.namespaceSeparator":
            case "redisOriginConfigBean.advancedConfig.executionTimeout":
               this.configsToRemove.add(config);
               break;
            case "redisOriginConfigBean.advancedConfig.connectionTimeout":
               this.configsToAdd.add(new Config("redisOriginConfigBean.connectionTimeout", config.getValue()));
               this.configsToRemove.add(config);
         }
      }

      configs.addAll(this.configsToAdd);
      configs.removeAll(this.configsToRemove);
   }

   private void upgradeV2toV3(List configs) {
      DataFormatUpgradeHelper.upgradeAvroParserWithSchemaRegistrySupport(configs);
   }
}
