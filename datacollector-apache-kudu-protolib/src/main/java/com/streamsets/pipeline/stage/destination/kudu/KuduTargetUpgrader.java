package com.streamsets.pipeline.stage.destination.kudu;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class KuduTargetUpgrader implements StageUpgrader {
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
            this.upgradeV5ToV6(configs);
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private void upgradeV1ToV2(List configs) {
      List configsToRemove = new ArrayList();
      List configsToAdd = new ArrayList();
      Iterator var4 = configs.iterator();

      while(var4.hasNext()) {
         Config config = (Config)var4.next();
         switch (config.getName()) {
            case "tableName":
               configsToAdd.add(new Config("tableNameTemplate", config.getValue()));
               configsToRemove.add(config);
         }
      }

      configs.addAll(configsToAdd);
      configs.removeAll(configsToRemove);
   }

   private void upgradeV2ToV3(List configs) {
      List configsToRemove = new ArrayList();
      List configsToAdd = new ArrayList();
      Iterator var4 = configs.iterator();

      while(var4.hasNext()) {
         Config config = (Config)var4.next();
         switch (config.getName()) {
            case "kuduMaster":
               configsToRemove.add(config);
               configsToAdd.add(new Config("kuduConfigBean.kuduMaster", config.getValue()));
               break;
            case "tableNameTemplate":
               configsToRemove.add(config);
               configsToAdd.add(new Config("kuduConfigBean.tableNameTemplate", config.getValue()));
               break;
            case "fieldMappingConfigs":
               configsToRemove.add(config);
               configsToAdd.add(new Config("kuduConfigBean.fieldMappingConfigs", config.getValue()));
               break;
            case "consistencyMode":
               configsToRemove.add(config);
               configsToAdd.add(new Config("kuduConfigBean.consistencyMode", config.getValue()));
               break;
            case "operationTimeout":
               configsToRemove.add(config);
               configsToAdd.add(new Config("kuduConfigBean.operationTimeout", config.getValue()));
         }
      }

      configsToAdd.add(new Config("kuduConfigBean.upsert", false));
      configs.removeAll(configsToRemove);
      configs.addAll(configsToAdd);
   }

   private void upgradeV3ToV4(List configs) {
      List configsToRemove = new ArrayList();
      List configsToAdd = new ArrayList();
      String upsert = "kuduConfigBean.upsert";
      Iterator var5 = configs.iterator();

      while(var5.hasNext()) {
         Config config = (Config)var5.next();
         if (config.getName().equals(upsert)) {
            if ((Boolean)config.getValue()) {
               configsToAdd.add(new Config("kuduConfigBean.defaultOperation", "UPSERT"));
            } else {
               configsToAdd.add(new Config("kuduConfigBean.defaultOperation", "INSERT"));
            }

            configsToRemove.add(config);
            break;
         }
      }

      configs.addAll(configsToAdd);
      configs.removeAll(configsToRemove);
   }

   private void upgradeV4ToV5(List configs) {
      configs.add(new Config("kuduConfigBean.adminOperationTimeout", 30000));
      configs.add(new Config("kuduConfigBean.numWorkers", 0));
   }

   private void upgradeV5ToV6(List configs) {
      List configsToRemove = new ArrayList();
      List configsToAdd = new ArrayList();
      configs.forEach((config) -> {
         if ("kuduConfigBean.adminOperationTimeout".equals(config.getName())) {
            configsToAdd.add(new Config("kuduConfigBean.connection.adminOperationTimeout", config.getValue()));
            configsToRemove.add(config);
         }

         if ("kuduConfigBean.kuduMaster".equals(config.getName())) {
            configsToAdd.add(new Config("kuduConfigBean.connection.kuduMaster", config.getValue()));
            configsToRemove.add(config);
         }

         if ("kuduConfigBean.numWorkers".equals(config.getName())) {
            configsToAdd.add(new Config("kuduConfigBean.connection.numWorkers", config.getValue()));
            configsToRemove.add(config);
         }

         if ("kuduConfigBean.operationTimeout".equals(config.getName())) {
            configsToAdd.add(new Config("kuduConfigBean.connection.operationTimeout", config.getValue()));
            configsToRemove.add(config);
         }

      });
      configs.removeAll(configsToRemove);
      configs.addAll(configsToAdd);
   }
}
