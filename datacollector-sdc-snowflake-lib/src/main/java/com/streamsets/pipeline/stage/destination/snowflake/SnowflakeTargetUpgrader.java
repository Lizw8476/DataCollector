package com.streamsets.pipeline.stage.destination.snowflake;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.upgrade.UpgraderUtils;
import java.util.List;

public class SnowflakeTargetUpgrader implements StageUpgrader {
   public List upgrade(List configs, StageUpgrader.Context context) {
      switch (context.getFromVersion()) {
         case 1:
            this.upgradeV1ToV2(configs);
            if (context.getToVersion() == 2) {
               break;
            }
         case 2:
            this.upgradeV2ToV3(configs);
            if (context.getToVersion() == 3) {
               break;
            }
         case 3:
            this.upgradeV3ToV4(configs);
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{context.getFromVersion()}));
      }

      return configs;
   }

   public void upgradeV1ToV2(List configs) {
      configs.add(new Config("config.s3Stage.useIAMRoles", false));
   }

   public void upgradeV2ToV3(List configs) {
      configs.add(new Config("config.snowflake.stageDatabase", ""));
      configs.add(new Config("config.snowflake.stageSchema", ""));
   }

   public void upgradeV3ToV4(List configs) {
      Config c = UpgraderUtils.getConfigWithName(configs, "config.snowflake.snowflakeRegion");
      if (c.getValue().toString().equals("US_WEST_1")) {
         UpgraderUtils.getAndRemoveConfigWithName(configs, "config.snowflake.snowflakeRegion");
         configs.add(new Config("config.snowflake.snowflakeRegion", "US_WEST_2"));
      }

   }
}
