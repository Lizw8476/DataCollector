package com.streamsets.pipeline.stage.origin.salesforce;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.salesforce.SubscriptionType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;

public class ForceSourceUpgrader implements StageUpgrader {
   public List upgrade(List configs, StageUpgrader.Context context) throws StageException {
      int fromVersion = context.getFromVersion();
      switch (fromVersion) {
         case 1:
            upgradeV1ToV2(configs);
            break;
         case 2:
            upgradeV2ToV3(configs);
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private static void upgradeV1ToV2(List configs) {
      configs.add(new Config("forceConfig.subscriptionType", SubscriptionType.PUSH_TOPIC));
   }

   private static void upgradeV2ToV3(List configs) {
      List names = Arrays.asList("usePKChunking", "chunkSize", "startId");
      List configsToRemove = new ArrayList();
      List configsToAdd = new ArrayList();
      Iterator var4 = configs.iterator();

      while(var4.hasNext()) {
         Config config = (Config)var4.next();
         switch (config.getName()) {
            case "forceConfig.usePKChunking":
               configsToRemove.add(config);
               configsToAdd.add(new Config("forceConfig.bulkConfig.usePKChunking", config.getValue()));
               break;
            case "forceConfig.chunkSize":
               configsToRemove.add(config);
               configsToAdd.add(new Config("forceConfig.bulkConfig.chunkSize", config.getValue()));
               break;
            case "forceConfig.startId":
               configsToRemove.add(config);
               configsToAdd.add(new Config("forceConfig.bulkConfig.startId", config.getValue()));
         }
      }

      configs.removeAll(configsToRemove);
      configs.addAll(configsToAdd);
   }
}
