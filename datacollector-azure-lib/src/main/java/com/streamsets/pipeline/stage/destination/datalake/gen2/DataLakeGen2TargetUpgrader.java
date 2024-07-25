package com.streamsets.pipeline.stage.destination.datalake.gen2;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.AzureUtils;
import java.util.List;

public class DataLakeGen2TargetUpgrader implements StageUpgrader {
   private final String prefix = "dataLakeGen2TargetConfig.";

   public List upgrade(List configs, StageUpgrader.Context context) throws StageException {
      int fromVersion = context.getFromVersion();
      switch (fromVersion) {
         case 1:
            AzureUtils.updateConfigsForConnections(configs, "dataLakeGen2TargetConfig.");
            return configs;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }
   }
}
