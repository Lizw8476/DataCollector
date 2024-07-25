package com.streamsets.pipeline.stage.origin.datalake.gen2;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.AzureUtils;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class DataLakeGen2SourceUpgrader implements StageUpgrader {
   private static final String PREFIX = "dataLakeGen2SourceConfigBean.";

   public List upgrade(List configs, StageUpgrader.Context context) throws StageException {
      int fromVersion = context.getFromVersion();
      switch (fromVersion) {
         case 1:
            upgradeV1toV2(configs);
            if (context.getToVersion() == 2) {
               break;
            }
         case 2:
            AzureUtils.updateConfigsForConnections(configs, "dataLakeGen2SourceConfigBean.");
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private static void upgradeV1toV2(List configs) {
      List configsToRemove = new ArrayList();
      Iterator var2 = configs.iterator();

      while(var2.hasNext()) {
         Config config = (Config)var2.next();
         if (config.getName().equals("conf.dataFormatConfig.preserveRootElement")) {
            configsToRemove.add(config);
         }
      }

      configs.removeAll(configsToRemove);
      configs.add(new Config("conf.dataFormatConfig.preserveRootElement", false));
   }
}
