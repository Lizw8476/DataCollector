package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.jdbc.parser.sql.UnsupportedFieldTypeValues;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class OracleCDCSourceUpgrader implements StageUpgrader {
   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            configs = upgradeV1ToV2(configs);
            if (toVersion == 2) {
               return configs;
            }
         case 2:
            configs = upgradeV2ToV3(configs);
            if (toVersion == 3) {
               return configs;
            }
         case 3:
            configs = upgradeV3ToV4(configs);
            if (toVersion == 4) {
               return configs;
            }
         case 4:
            configs = upgradeV4ToV5(configs);
            if (toVersion == 5) {
               return configs;
            }
         case 5:
            configs = upgradeV5ToV6(configs);
            if (toVersion == 6) {
               return configs;
            }
         case 6:
            configs = upgradeV6ToV7(configs);
            if (toVersion == 7) {
               return configs;
            }
         case 7:
            configs = upgradeV7ToV8(configs);
            if (toVersion == 8) {
               return configs;
            }
         case 8:
            configs = upgradeV8ToV9(configs);
            if (toVersion == 9) {
               return configs;
            }
         case 9:
            configs = upgradeV9ToV10(configs);
            if (toVersion == 10) {
               return configs;
            }
         case 10:
            return upgradeV10ToV11(configs);
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }
   }

   private static List upgradeV1ToV2(List configs) {
      configs.add(new Config("oracleCDCConfigBean.txnWindow", "${1 * HOURS}"));
      configs.add(new Config("oracleCDCConfigBean.logminerWindow", "${2 * HOURS}"));
      return configs;
   }

   private static List upgradeV2ToV3(List configs) {
      configs.add(new Config("oracleCDCConfigBean.bufferLocally", false));
      configs.add(new Config("oracleCDCConfigBean.discardExpired", false));
      configs.add(new Config("oracleCDCConfigBean.unsupportedFieldOp", UnsupportedFieldTypeValues.TO_ERROR));
      configs.add(new Config("oracleCDCConfigBean.keepOriginalQuery", false));
      configs.add(new Config("oracleCDCConfigBean.dbTimeZone", ZoneId.systemDefault().getId()));
      configs.add(new Config("oracleCDCConfigBean.queryTimeout", "${5 * MINUTES}"));
      return configs;
   }

   private static List upgradeV3ToV4(List configs) {
      configs.add(new Config("oracleCDCConfigBean.jdbcFetchSize", 1));
      return configs;
   }

   private static List upgradeV4ToV5(List configs) {
      configs.add(new Config("oracleCDCConfigBean.sendUnsupportedFields", false));
      return configs;
   }

   private static List upgradeV5ToV6(List<Config> configs) {
      List configsToSave = (List)configs.stream().filter((configx) -> {
         return configx.getName().equals("oracleCDCConfigBean.baseConfigBean.database") || configx.getName().equals("oracleCDCConfigBean.baseConfigBean.tables") || configx.getName().equals("oracleCDCConfigBean.baseConfigBean.excludePattern");
      }).collect(Collectors.toList());
      configs.removeAll(configsToSave);
      String schema = null;
      List tables = Collections.emptyList();
      String excludePattern = null;
      Iterator var5 = configsToSave.iterator();

      String table;
      while(var5.hasNext()) {
         Config config = (Config)var5.next();
         switch (config.getName()) {
            case "oracleCDCConfigBean.baseConfigBean.database":
               schema = (String)config.getValue();
               break;
            case "oracleCDCConfigBean.baseConfigBean.tables":
               tables = (List)Optional.ofNullable((List)config.getValue()).orElse(Collections.emptyList());
               break;
            case "oracleCDCConfigBean.baseConfigBean.excludePattern":
               excludePattern = (String)config.getValue();
         }
      }

      List schemaTables = new ArrayList();
      Iterator var10 = tables.iterator();

      while(var10.hasNext()) {
         table = (String)var10.next();
         LinkedHashMap schemaTable = new LinkedHashMap();
         schemaTable.put("schema", schema);
         schemaTable.put("table", table);
         schemaTable.put("excludePattern", excludePattern);
         schemaTables.add(schemaTable);
      }

      configs.add(new Config("oracleCDCConfigBean.baseConfigBean.schemaTableConfigs", schemaTables));
      return configs;
   }

   private static List upgradeV6ToV7(List configs) {
      configs.add(new Config("oracleCDCConfigBean.parseQuery", true));
      return configs;
   }

   private static List upgradeV7ToV8(List configs) {
      configs.add(new Config("oracleCDCConfigBean.useNewParser", false));
      configs.add(new Config("oracleCDCConfigBean.parseThreadPoolSize", 1));
      return configs;
   }

   private static List upgradeV8ToV9(List<Config> configs) {
      return (List)configs.parallelStream().filter((config) -> {
         return !config.getName().equals("oracleCDCConfigBean.queryTimeout");
      }).collect(Collectors.toList());
   }

   private static List upgradeV9ToV10(List<Config> configs) {
      Config fetchSize = (Config)configs.parallelStream().filter((config) -> {
         return config.getName().equals("oracleCDCConfigBean.jdbcFetchSize");
      }).findAny().get();
      configs.add(new Config("oracleCDCConfigBean.fetchSizeLatest", fetchSize.getValue()));
      return configs;
   }

   private static List upgradeV10ToV11(List configs) {
      configs.add(new Config("oracleCDCConfigBean.durationDictExtract", -1));
      return configs;
   }
}
