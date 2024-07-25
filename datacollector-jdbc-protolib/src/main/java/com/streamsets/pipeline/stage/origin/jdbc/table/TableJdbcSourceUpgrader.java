package com.streamsets.pipeline.stage.origin.jdbc.table;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.upgrade.UpgraderUtils;
import com.streamsets.pipeline.stage.origin.jdbc.CommonSourceConfigBean;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TableJdbcSourceUpgrader implements StageUpgrader {
   private static final Logger LOG = LoggerFactory.getLogger(TableJdbcSourceUpgrader.class);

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
            if (toVersion == 4) {
               break;
            }
         case 4:
            this.upgradeV4ToV5(configs);
            if (toVersion == 5) {
               break;
            }
         case 5:
         case 6:
            this.removeDriverClassNameAndTestQuery(configs);
         case 7:
         case 8:
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private void upgradeV1ToV2(List configs) {
      configs.add(new Config("tableJdbcConfigBean.numberOfBatchesFromRs", -1));
      configs.add(new Config("tableJdbcConfigBean.numberOfThreads", 1));
      configs.add(new Config("tableJdbcConfigBean.quoteChar", QuoteChar.NONE));
      configs.add(new Config("commonSourceConfigBean.numSQLErrorRetries", 0));
   }

   private void upgradeV2ToV3(List configs) {
      Config tableConfigs = UpgraderUtils.getConfigWithName(configs, "tableJdbcConfigBean.tableConfigs");
      List tableConfigsMap = (List)tableConfigs.getValue();
      Iterator var4 = tableConfigsMap.iterator();

      while(var4.hasNext()) {
         LinkedHashMap tableConfigMap = (LinkedHashMap)var4.next();
         tableConfigMap.put("partitioningMode", PartitioningMode.DISABLED.name());
         tableConfigMap.put("partitionSize", "1000000");
         tableConfigMap.put("maxNumActivePartitions", -1);
      }

   }

   private void upgradeV3ToV4(List configs) {
      Config tableConfigs = UpgraderUtils.getConfigWithName(configs, "tableJdbcConfigBean.tableConfigs");
      List tableConfigsMap = (List)tableConfigs.getValue();
      Iterator var4 = tableConfigsMap.iterator();

      while(var4.hasNext()) {
         LinkedHashMap tableConfigMap = (LinkedHashMap)var4.next();
         tableConfigMap.put("enableNonIncremental", true);
      }

   }

   private void upgradeV4ToV5(List configs) {
      configs.add(new Config("commonSourceConfigBean.allowLateTable", false));
      String numThreadsField = "tableJdbcConfigBean.numberOfThreads";
      Config numThreadsConfig = UpgraderUtils.getConfigWithName(configs, "tableJdbcConfigBean.numberOfThreads");
      if (numThreadsConfig == null) {
         throw new IllegalStateException(String.format("%s config was not found in configs: %s", "tableJdbcConfigBean.numberOfThreads", configs));
      } else {
         Object numThreadsObj = numThreadsConfig.getValue();
         int numThreads;
         if (numThreadsObj instanceof String) {
            numThreads = 2;
            LOG.info("Could not evaluate expression {} for numThreads; for the purpose of upgrading config to queriesPerSecond, using a default value of {}", numThreadsObj, numThreads);
         } else if (numThreadsObj instanceof Integer) {
            numThreads = (Integer)numThreadsObj;
         } else {
            numThreads = 1;
            LOG.error("Unrecognized type - {} - for numThreads value; for the purpose of upgrading config to queriesPerSecond, using a default value of {}", numThreadsObj, numThreads);
         }

         CommonSourceConfigBean.upgradeRateLimitConfigs(configs, "commonSourceConfigBean", numThreads);
      }
   }

   public void removeDriverClassNameAndTestQuery(List configs) {
      List configsToRemove = new ArrayList();
      Iterator var3 = configs.iterator();

      while(var3.hasNext()) {
         Config config = (Config)var3.next();
         switch (config.getName()) {
            case "hikariConfigBean.driverClassName":
            case "hikariConfigBean.connectionTestQuery":
               configsToRemove.add(config);
         }
      }

      configs.removeAll(configsToRemove);
   }
}
