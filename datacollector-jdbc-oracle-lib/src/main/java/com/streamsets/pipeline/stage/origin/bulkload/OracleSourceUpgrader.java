package com.streamsets.pipeline.stage.origin.bulkload;

import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.List;

public class OracleSourceUpgrader implements StageUpgrader {
   public List upgrade(List configs, StageUpgrader.Context context) {
      int fromVersion = context.getFromVersion();
      int toVersion = context.getToVersion();
      switch (fromVersion) {
         case 1:
            if (toVersion == 2) {
               return configs;
            }
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }
   }
}
