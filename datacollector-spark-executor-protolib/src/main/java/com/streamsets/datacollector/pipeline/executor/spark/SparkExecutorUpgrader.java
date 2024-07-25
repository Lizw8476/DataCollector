package com.streamsets.datacollector.pipeline.executor.spark;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.List;
import java.util.stream.Collectors;

public class SparkExecutorUpgrader implements StageUpgrader {
   public List upgrade(List configs, StageUpgrader.Context context) throws StageException {
      int fromVersion = context.getFromVersion();
      switch (fromVersion) {
         case 1:
            return upgradeV1ToV2(configs);
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }
   }

   private static List upgradeV1ToV2(List configs) {
      return (List)configs.parallelStream().filter((config) -> {
         return !config.getName().startsWith("conf.databricks") && !config.getName().equals("conf.credentialsConfigBean.username") && !config.getName().equals("conf.credentialsConfigBean.password") && !config.getName().equals("conf.clusterManager");
      }).collect(Collectors.toList());
   }
}
