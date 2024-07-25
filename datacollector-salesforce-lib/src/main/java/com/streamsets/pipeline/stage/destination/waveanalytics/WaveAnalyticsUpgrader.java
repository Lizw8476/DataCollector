package com.streamsets.pipeline.stage.destination.waveanalytics;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Iterator;
import java.util.List;

public class WaveAnalyticsUpgrader implements StageUpgrader {
   public List upgrade(List configs, StageUpgrader.Context context) throws StageException {
      int fromVersion = context.getFromVersion();
      switch (fromVersion) {
         case 1:
            upgradeV1ToV2(configs);
            return configs;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }
   }

   private static void upgradeV1ToV2(List configs) {
      boolean foundAppendTimestamp = false;
      Iterator var2 = configs.iterator();

      while(var2.hasNext()) {
         Config config = (Config)var2.next();
         if (config.getName().equals("conf.appendTimestamp")) {
            foundAppendTimestamp = true;
            break;
         }
      }

      if (!foundAppendTimestamp) {
         configs.add(new Config("conf.appendTimestamp", true));
      }

   }
}
