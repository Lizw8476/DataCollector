package com.streamsets.pipeline.stage.pubsub.destination;

import com.google.common.base.Joiner;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.List;

public class PubSubTargetUpgrader implements StageUpgrader {
   private static final String PUB_SUB_TARGET_CONFIG = "conf";

   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List<Config> configs) throws StageException {
      switch (fromVersion) {
         case 1:
            upgradeV1ToV2(configs);
            if (toVersion == 2) {
               return configs;
            }
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }
   }

   private static void upgradeV1ToV2(List<Config> configs) {
      Joiner p = Joiner.on(".");
      configs.add(new Config(p.join("conf", "requestBytesThreshold", new Object[0]), 1000));
      configs.add(new Config(p.join("conf", "elementsCountThreshold", new Object[0]), 100));
      configs.add(new Config(p.join("conf", "defaultDelayThreshold", new Object[0]), 1));
      configs.add(new Config(p.join("conf", "batchingEnabled", new Object[0]), true));
      configs.add(new Config(p.join("conf", "maxOutstandingElementCount", new Object[0]), 0));
      configs.add(new Config(p.join("conf", "maxOutstandingRequestBytes", new Object[0]), 0));
      configs.add(new Config(p.join("conf", "limitExceededBehavior", new Object[0]), LimitExceededBehaviour.BLOCK));
   }
}
