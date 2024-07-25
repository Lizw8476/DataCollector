package com.streamsets.pipeline.stage.origin.jdbc.cdc.sqlserver;

import com.google.common.base.Strings;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.upgrade.UpgraderUtils;
import com.streamsets.pipeline.stage.origin.jdbc.CommonSourceConfigBean;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class SQLServerCDCSourceUpgrader implements StageUpgrader {
   public static final String TABLECONFIG = "cdcTableJdbcConfigBean.tableConfigs";
   public static final String ALLOW_LATE_TABLE = "commonSourceConfigBean.allowLateTable";
   public static final String USE_TABLE = "cdcTableJdbcConfigBean.useTable";
   public static final String TXN_WINDOW = "commonSourceConfigBean.txnWindow";
   private static final String SCHEMA_CONFIG = "schema";
   private static final String TABLEPATTERN_CONFIG = "tablePattern";
   private static final String TABLE_EXCLUSION_CONFIG = "tableExclusionPattern";
   private static final String TABLE_INITIALOFFSET_CONFIG = "initialOffset";
   private static final String TABLE_CAPTURE_INSTANCE_CONFIG = "capture_instance";
   private static final String TABLE_TIMEZONE_ID = "cdcTableJdbcConfigBean.timeZoneID";

   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            upgradeV1ToV2(configs);
            if (toVersion == 2) {
               break;
            }
         case 2:
            upgradeV2ToV3(configs);
            if (toVersion == 3) {
               break;
            }
         case 3:
            upgradeV3ToV4(configs);
            if (toVersion == 4) {
               break;
            }
         case 4:
            upgradeV4ToV5(configs);
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private static void upgradeV1ToV2(List configs) {
      Config removeConfig = null;
      Config addConfig = null;
      configs.add(new Config("commonSourceConfigBean.allowLateTable", false));
      Iterator var3 = configs.iterator();

      while(var3.hasNext()) {
         Config config = (Config)var3.next();
         if ("cdcTableJdbcConfigBean.tableConfigs".equals(config.getName())) {
            List tableConfig = (List)config.getValue();
            ArrayList newconfig = new ArrayList();

            HashMap newTableConfig;
            for(Iterator var7 = tableConfig.iterator(); var7.hasNext(); newconfig.add(newTableConfig)) {
               Map tableConfig2 = (Map)var7.next();
               String tablePattern = (String)tableConfig2.get("tablePattern");
               String schema = (String)tableConfig2.get("schema");
               String initialOffset = (String)tableConfig2.get("initialOffset");
               String tableExclusion = (String)tableConfig2.get("tableExclusionPattern");
               StringBuilder captureInstance = new StringBuilder();
               captureInstance.append(Strings.isNullOrEmpty(schema) ? "%" : schema);
               captureInstance.append("_");
               captureInstance.append(Strings.isNullOrEmpty(tablePattern) ? "%" : tablePattern);
               newTableConfig = new HashMap();
               newTableConfig.put("capture_instance", captureInstance.toString());
               if (!Strings.isNullOrEmpty(initialOffset)) {
                  newTableConfig.put("initialOffset", initialOffset);
               }

               if (!Strings.isNullOrEmpty(tableExclusion)) {
                  newTableConfig.put("tableExclusionPattern", tableExclusion);
               }
            }

            removeConfig = config;
            addConfig = new Config("cdcTableJdbcConfigBean.tableConfigs", newconfig);
            break;
         }
      }

      if (removeConfig != null) {
         configs.add(addConfig);
         configs.remove(removeConfig);
      }

   }

   private static void upgradeV2ToV3(List configs) {
      Iterator var1 = configs.iterator();

      Config numThreadsConfig;
      while(var1.hasNext()) {
         numThreadsConfig = (Config)var1.next();
         if ("cdcTableJdbcConfigBean.timeZoneID".equals(numThreadsConfig.getName())) {
            configs.remove(numThreadsConfig);
            break;
         }
      }

      String numThreadsField = "cdcTableJdbcConfigBean.numberOfThreads";
      numThreadsConfig = UpgraderUtils.getConfigWithName(configs, "cdcTableJdbcConfigBean.numberOfThreads");
      if (numThreadsConfig == null) {
         throw new IllegalStateException(String.format("%s config was not found in configs: %s", "cdcTableJdbcConfigBean.numberOfThreads", configs));
      } else {
         int numThreads = (Integer)numThreadsConfig.getValue();
         CommonSourceConfigBean.upgradeRateLimitConfigs(configs, "commonSourceConfigBean", numThreads);
      }
   }

   private static void upgradeV3ToV4(List configs) {
      Config removeConfig = null;
      Config addConfig = null;
      Iterator var3 = configs.iterator();

      while(var3.hasNext()) {
         Config config = (Config)var3.next();
         if ("cdcTableJdbcConfigBean.tableConfigs".equals(config.getName())) {
            List tableConfig = (List)config.getValue();
            ArrayList newconfig = new ArrayList();

            HashMap newTableConfig;
            for(Iterator var7 = tableConfig.iterator(); var7.hasNext(); newconfig.add(newTableConfig)) {
               Map tableConfig2 = (Map)var7.next();
               String captureInstanceName = (String)tableConfig2.get("capture_instance");
               String initialOffset = (String)tableConfig2.get("initialOffset");
               String tableExclusion = (String)tableConfig2.get("tableExclusionPattern");
               newTableConfig = new HashMap();
               if (captureInstanceName.endsWith("_CT")) {
                  int lastIndex = captureInstanceName.lastIndexOf("_CT");
                  String newCaptureInstanceName = captureInstanceName.substring(0, lastIndex);
                  newTableConfig.put("capture_instance", newCaptureInstanceName);
               } else {
                  newTableConfig.put("capture_instance", captureInstanceName);
               }

               if (!Strings.isNullOrEmpty(initialOffset)) {
                  newTableConfig.put("initialOffset", initialOffset);
               }

               if (!Strings.isNullOrEmpty(tableExclusion)) {
                  newTableConfig.put("tableExclusionPattern", tableExclusion);
               }
            }

            removeConfig = config;
            addConfig = new Config("cdcTableJdbcConfigBean.tableConfigs", newconfig);
            break;
         }
      }

      if (removeConfig != null) {
         configs.add(addConfig);
         configs.remove(removeConfig);
      }

   }

   private static void upgradeV4ToV5(List configs) {
      configs.add(new Config("cdcTableJdbcConfigBean.useTable", true));
      configs.add(new Config("commonSourceConfigBean.txnWindow", "${1 * HOURS}"));
   }
}
