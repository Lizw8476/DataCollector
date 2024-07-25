package com.streamsets.pipeline.stage.destination.mongodb;

import com.google.common.collect.ImmutableList;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.common.mongodb.AuthenticationType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;

public class MongoDBTargetUpgrader implements StageUpgrader {
   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            this.upgradeV1ToV2(configs);
            if (toVersion == 2) {
               break;
            }
         case 2:
            this.upgradeV2toV3(configs);
            if (toVersion == 3) {
               break;
            }
         case 3:
            this.upgradeV3toV4(configs);
            if (toVersion == 4) {
               break;
            }
         case 4:
            this.upgradeV4toV5(configs);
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
            case "mongoTargetConfigBean.mongoClientURI":
               configsToAdd.add(new Config("configBean.mongoConfig.connectionString", config.getValue()));
               configsToRemove.add(config);
               break;
            case "mongoTargetConfigBean.database":
               configsToAdd.add(new Config("configBean.mongoConfig.database", config.getValue()));
               configsToRemove.add(config);
               break;
            case "mongoTargetConfigBean.collection":
               configsToAdd.add(new Config("configBean.mongoConfig.collection", config.getValue()));
               configsToRemove.add(config);
               break;
            case "mongoTargetConfigBean.uniqueKeyField":
               configsToAdd.add(new Config("configBean.uniqueKeyField", config.getValue()));
               configsToRemove.add(config);
               break;
            case "mongoTargetConfigBean.writeConcern":
               configsToAdd.add(new Config("configBean.writeConcern", config.getValue()));
               configsToRemove.add(config);
         }
      }

      configsToAdd.add(new Config("configBean.mongoConfig.authenticationType", AuthenticationType.NONE));
      configsToAdd.add(new Config("configBean.mongoConfig.username", ""));
      configsToAdd.add(new Config("configBean.mongoConfig.password", ""));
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

   private void upgradeV2toV3(List configs) {
      configs.add(new Config("configBean.isUpsert", false));
   }

   private void upgradeV3toV4(List configs) {
      configs.add(new Config("configBean.mongoConfig.authSource", ""));
   }

   private void upgradeV4toV5(List configs) {
      String configToChange = "configBean.uniqueKeyField";
      List remove = (List)configs.stream().filter((c) -> {
         return c.getName().equals(configToChange);
      }).collect(Collectors.toList());
      configs.removeAll(remove);
      configs.add(new Config(configToChange, !remove.isEmpty() && ((Config)remove.get(0)).getValue() != null ? ImmutableList.of(((Config)remove.get(0)).getValue()) : Collections.emptyList()));
   }
}
