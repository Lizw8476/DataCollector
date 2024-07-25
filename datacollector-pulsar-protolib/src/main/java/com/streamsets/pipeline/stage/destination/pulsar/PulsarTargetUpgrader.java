package com.streamsets.pipeline.stage.destination.pulsar;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.List;

public class PulsarTargetUpgrader implements StageUpgrader {
   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) {
      switch (fromVersion) {
         case 1:
            this.upgradeV1ToV2(configs);
            if (toVersion == 2) {
               return configs;
            }
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }
   }

   private void upgradeV1ToV2(List configs) {
      configs.add(new Config("pulsarConfig.maxPendingMessages", 1000));
      configs.add(new Config("pulsarConfig.asyncSend", true));
      configs.add(new Config("pulsarConfig.enableBatching", true));
      configs.add(new Config("pulsarConfig.batchMaxMessages", 2000));
      configs.add(new Config("pulsarConfig.batchMaxPublishDelay", 1000));
   }
}
