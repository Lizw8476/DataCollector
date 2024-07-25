package com.streamsets.pipeline.stage.origin.mongodb;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class MongoDBSourceUpgrader implements StageUpgrader {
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
            this.upgradeV3toV4(configs);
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
            case "mongoConnectionString":
               configsToAdd.add(new Config("configBean.mongoConfig.connectionString", config.getValue()));
               configsToRemove.add(config);
               break;
            case "database":
               configsToAdd.add(new Config("configBean.mongoConfig.database", config.getValue()));
               configsToRemove.add(config);
               break;
            case "collection":
               configsToAdd.add(new Config("configBean.mongoConfig.collection", config.getValue()));
               configsToRemove.add(config);
               break;
            case "authenticationType":
               configsToAdd.add(new Config("configBean.mongoConfig.authenticationType", config.getValue()));
               configsToRemove.add(config);
               break;
            case "username":
               configsToAdd.add(new Config("configBean.mongoConfig.username", config.getValue()));
               configsToRemove.add(config);
               break;
            case "password":
               configsToAdd.add(new Config("configBean.mongoConfig.password", config.getValue()));
               configsToRemove.add(config);
               break;
            case "isCapped":
               configsToAdd.add(new Config("configBean.isCapped", config.getValue()));
               configsToRemove.add(config);
               break;
            case "initialOffset":
               configsToAdd.add(new Config("configBean.initialOffset", config.getValue()));
               configsToRemove.add(config);
               break;
            case "offsetField":
               configsToAdd.add(new Config("configBean.offsetField", config.getValue()));
               configsToRemove.add(config);
               break;
            case "batchSize":
               configsToAdd.add(new Config("configBean.batchSize", config.getValue()));
               configsToRemove.add(config);
               break;
            case "maxBatchWaitTime":
               configsToAdd.add(new Config("configBean.maxBatchWaitTime", config.getValue()));
               configsToRemove.add(config);
               break;
            case "readPreference":
               configsToAdd.add(new Config("configBean.readPreference", config.getValue()));
               configsToRemove.add(config);
         }
      }

      configsToAdd.add(new Config("configBean.mongoConfig.connectionsPerHost", 100));
      configsToAdd.add(new Config("configBean.mongoConfig.minConnectionsPerHost", 0));
      configsToAdd.add(new Config("configBean.mongoConfig.connectTimeout", 10000));
      configsToAdd.add(new Config("configBean.mongoConfig.maxConnectionIdleTime", 0));
      configsToAdd.add(new Config("configBean.mongoConfig.maxConnectionLifeTime", 0));
      configsToAdd.add(new Config("configBean.mongoConfig.maxWaitTime", 120000));
      configsToAdd.add(new Config("configBean.mongoConfig.serverSelectionTimeout", 30000));
      configsToAdd.add(new Config("configBean.mongoConfig.threadsAllowedToBlockForConnectionMultiplier", 5));
      configsToAdd.add(new Config("configBean.mongoConfig.heartbeatFrequency", 10000));
      configsToAdd.add(new Config("configBean.mongoConfig.minHeartbeatFrequency", 500));
      configsToAdd.add(new Config("configBean.mongoConfig.heartbeatConnectTimeout", 20000));
      configsToAdd.add(new Config("configBean.mongoConfig.heartbeatSocketTimeout", 20000));
      configsToAdd.add(new Config("configBean.mongoConfig.localThreshold", 15));
      configsToAdd.add(new Config("configBean.mongoConfig.requiredReplicaSetName", ""));
      configsToAdd.add(new Config("configBean.mongoConfig.cursorFinalizerEnabled", true));
      configsToAdd.add(new Config("configBean.mongoConfig.socketKeepAlive", false));
      configsToAdd.add(new Config("configBean.mongoConfig.socketTimeout", 0));
      configsToAdd.add(new Config("configBean.mongoConfig.sslEnabled", false));
      configsToAdd.add(new Config("configBean.mongoConfig.sslInvalidHostNameAllowed", false));
      configs.addAll(configsToAdd);
      configs.removeAll(configsToRemove);
   }

   private void upgradeV2ToV3(List configs) {
      configs.add(new Config("configBean.offsetType", OffsetFieldType.OBJECTID));
   }

   private void upgradeV3toV4(List configs) {
      configs.add(new Config("configBean.mongoConfig.authSource", ""));
   }
}
