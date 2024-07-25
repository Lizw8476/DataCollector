package com.streamsets.pipeline.stage.executor.jdbc;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.jdbc.JdbcBaseUpgrader;
import java.util.List;

public class JdbcQueryExecutorUpgrader extends JdbcBaseUpgrader {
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
      configs.add(new Config("config.batchCommit", false));
   }

   private void upgradeV2toV3(List configs) {
      configs.add(new Config("config.parallel", false));
   }
}
