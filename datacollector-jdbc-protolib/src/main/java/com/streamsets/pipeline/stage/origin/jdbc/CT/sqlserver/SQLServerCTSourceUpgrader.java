package com.streamsets.pipeline.stage.origin.jdbc.CT.sqlserver;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.upgrade.UpgraderUtils;
import com.streamsets.pipeline.stage.origin.jdbc.CommonSourceConfigBean;
import java.util.List;

public class SQLServerCTSourceUpgrader implements StageUpgrader {
   public static final String ALLOW_LATE_TABLE = "commonSourceConfigBean.allowLateTable";

   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            this.upgradeV1ToV2(configs);
            return configs;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }
   }

   private void upgradeV1ToV2(List configs) {
      configs.add(new Config("commonSourceConfigBean.allowLateTable", false));
      String numThreadsField = "ctTableJdbcConfigBean.numberOfThreads";
      Config numThreadsConfig = UpgraderUtils.getConfigWithName(configs, "ctTableJdbcConfigBean.numberOfThreads");
      if (numThreadsConfig == null) {
         throw new IllegalStateException(String.format("%s config was not found in configs: %s", "ctTableJdbcConfigBean.numberOfThreads", configs));
      } else {
         int numThreads = (Integer)numThreadsConfig.getValue();
         CommonSourceConfigBean.upgradeRateLimitConfigs(configs, "commonSourceConfigBean", numThreads);
      }
   }
}
