package com.streamsets.pipeline.stage.processor.lookup;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.salesforce.LookupMode;
import com.streamsets.pipeline.stage.common.MissingValuesBehavior;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class ForceLookupProcessorUpgrader implements StageUpgrader {
   private static final String CACHE_CONFIG = "cacheConfig";

   public List upgrade(List configs, StageUpgrader.Context context) throws StageException {
      int fromVersion = context.getFromVersion();
      switch (fromVersion) {
         case 1:
            this.upgradeV1ToV2(configs);
            break;
         case 2:
            this.upgradeV2ToV3(configs);
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private void upgradeV1ToV2(List configs) {
      String lookupMode = LookupMode.QUERY.name();
      Iterator var3 = configs.iterator();

      while(var3.hasNext()) {
         Config config = (Config)var3.next();
         if (config.getName().equals("forceConfig.lookupMode")) {
            lookupMode = config.getValue().toString();
            break;
         }
      }

      configs.add(new Config("forceConfig.missingValuesBehavior", lookupMode.equals(LookupMode.QUERY.name()) ? MissingValuesBehavior.SEND_TO_ERROR : MissingValuesBehavior.PASS_RECORD_ON));
   }

   private void upgradeV2ToV3(List configs) {
      List configsToRemove = new ArrayList();
      List configsToAdd = new ArrayList();
      configsToAdd.add(new Config("forceConfig.queryExistingData", true));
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
