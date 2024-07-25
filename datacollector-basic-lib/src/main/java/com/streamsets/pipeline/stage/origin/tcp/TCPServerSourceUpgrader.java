package com.streamsets.pipeline.stage.origin.tcp;

import com.google.common.base.Charsets;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.List;

public class TCPServerSourceUpgrader implements StageUpgrader {
   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            this.upgradeV1ToV2(configs);
            if (toVersion == 2) {
               break;
            }
         case 2:
            this.upgradeV2ToV3(configs);
            if (toVersion == 3) {
               break;
            }
         case 3:
            this.upgradeV3ToV4(configs);
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private void upgradeV1ToV2(List configs) {
      configs.add(new Config("conf.lengthFieldCharset", Charsets.UTF_8.name()));
   }

   private void upgradeV2ToV3(List configs) {
      configs.add(new Config("conf.readTimeout", 300));
   }

   private void upgradeV3ToV4(List<Config> configs) {
      if (configs.removeIf((config) -> {
         return "conf.readTimeout".equals(config.getName()) && ((Integer)config.getValue() <= 0 || (Integer)config.getValue() > 3600);
      })) {
         configs.add(new Config("conf.readTimeout", 3600));
      }

   }
}
