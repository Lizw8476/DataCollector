package com.streamsets.pipeline.stage.processor.geolocation;

import com.google.api.client.util.Lists;
import com.google.common.collect.ImmutableMap;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class GeolocationProcessorUpgrader implements StageUpgrader {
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
      configs.add(new Config("geoIP2DBType", "COUNTRY"));
   }

   private void upgradeV2ToV3(List configs) {
      configs.add(new Config("missingAddressAction", "REPLACE_WITH_NULLS"));
   }

   private void upgradeV3ToV4(List configs) {
      List configsToRemove = new ArrayList();
      String geoIP2DBFile = null;
      String geoIP2DBType = null;
      Iterator var5 = configs.iterator();

      while(var5.hasNext()) {
         Config config = (Config)var5.next();
         switch (config.getName()) {
            case "geoIP2DBFile":
               configsToRemove.add(config);
               geoIP2DBFile = config.getValue().toString();
               break;
            case "geoIP2DBType":
               configsToRemove.add(config);
               geoIP2DBType = config.getValue().toString();
         }
      }

      configs.removeAll(configsToRemove);
      List dbConfigs = Lists.newArrayList();
      Map dbConfig = ImmutableMap.of("geoIP2DBFile", geoIP2DBFile, "geoIP2DBType", geoIP2DBType);
      dbConfigs.add(dbConfig);
      configs.add(new Config("dbConfigs", dbConfigs));
   }
}
