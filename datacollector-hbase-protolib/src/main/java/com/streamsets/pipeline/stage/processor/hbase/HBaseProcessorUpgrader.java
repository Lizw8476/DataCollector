package com.streamsets.pipeline.stage.processor.hbase;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class HBaseProcessorUpgrader implements StageUpgrader {
   private static final String ZOOKEEPER_PARENT_ZNODE_OLD = "conf.hBaseConnectionConfig.zookeeperParentZnode";
   private static final String ZOOKEEPER_PARENT_ZNODE = "conf.hBaseConnectionConfig.zookeeperParentZNode";

   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            upgradeV1ToV2(configs);
            if (toVersion == 2) {
               break;
            }
         case 2:
            upgradeV2toV3(configs);
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private static void upgradeV1ToV2(List configs) {
      String lookupsConfigName = "conf.lookups";
      String tablesConfigName = "tables";
      Iterator var3 = configs.iterator();

      while(true) {
         Config config;
         do {
            if (!var3.hasNext()) {
               return;
            }

            config = (Config)var3.next();
         } while(!"conf.lookups".equals(config.getName()));

         List lookupConfigs = (List)config.getValue();
         Iterator var6 = lookupConfigs.iterator();

         while(var6.hasNext()) {
            Map lookupConfig = (Map)var6.next();
            lookupConfig.remove("tables");
         }
      }
   }

   private static void upgradeV2toV3(List configs) {
      Config oldZnodeConfig = null;
      Iterator var2 = configs.iterator();

      while(var2.hasNext()) {
         Config config = (Config)var2.next();
         if ("conf.hBaseConnectionConfig.zookeeperParentZnode".equals(config.getName())) {
            oldZnodeConfig = config;
            break;
         }
      }

      if (oldZnodeConfig != null) {
         configs.add(new Config("conf.hBaseConnectionConfig.zookeeperParentZNode", oldZnodeConfig.getValue()));
         configs.remove(oldZnodeConfig);
      }

   }
}
