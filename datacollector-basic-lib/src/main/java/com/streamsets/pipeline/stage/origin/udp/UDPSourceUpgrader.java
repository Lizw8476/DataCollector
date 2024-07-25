package com.streamsets.pipeline.stage.origin.udp;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.upgrade.UpgraderUtils;
import java.util.List;

public class UDPSourceUpgrader implements StageUpgrader {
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
      configs.add(new Config("enableEpoll", false));
      configs.add(new Config("numThreads", 1));
   }

   private static void upgradeV2ToV3(List configs) {
      configs.add(new Config("rawDataMode", UDPSourceConfigBean.DEFAULT_RAW_DATA_MODE));
      configs.add(new Config("rawDataCharset", "UTF-8"));
      configs.add(new Config("rawDataOutputField", "/data"));
      configs.add(new Config("rawDataMultipleValuesBehavior", UDPSourceConfigBean.DEFAULT_RAW_DATA_MULTI_VALUES_BEHAVIOR));
      configs.add(new Config("rawDataSeparatorBytes", "\\u000A"));
   }

   private static void upgradeV3ToV4(List configs) {
      UpgraderUtils.prependToAll(configs, "conf.", new String[]{"stageOnRecordError", "stageRequiredFields", "stageRecordPreconditions"});
   }
}
