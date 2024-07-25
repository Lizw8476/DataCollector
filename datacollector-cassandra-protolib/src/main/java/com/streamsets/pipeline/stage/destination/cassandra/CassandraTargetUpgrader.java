package com.streamsets.pipeline.stage.destination.cassandra;

import com.datastax.driver.core.ProtocolVersion;
import com.datastax.driver.core.BatchStatement.Type;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.connection.cassandra.AuthProviderOption;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;

public class CassandraTargetUpgrader implements StageUpgrader {
   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      List newConfigs = configs;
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
            newConfigs = this.upgradeV3ToV4(configs);
            if (toVersion == 4) {
               break;
            }
         case 4:
            newConfigs = this.upgradeV4ToV5(newConfigs);
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return newConfigs;
   }

   private List upgradeV4ToV5(List configs) {
      configs.add(new Config("conf.authProviderOption", AuthProviderOption.NONE));
      return (List)configs.stream().filter((c) -> {
         return !"conf.useCredentials".equals(c.getName());
      }).collect(Collectors.toList());
   }

   private void upgradeV1ToV2(List configs) {
      configs.add(new Config("compression", CassandraCompressionCodec.NONE));
   }

   private void upgradeV2ToV3(List configs) {
      configs.add(new Config("protocolVersion", ProtocolVersion.V3));
   }

   private List upgradeV3ToV4(List configs) {
      List configsToRemove = new ArrayList();
      List configsToAdd = new ArrayList();
      Iterator var4 = configs.iterator();

      while(var4.hasNext()) {
         Config conf = (Config)var4.next();
         switch (conf.getName()) {
            case "contactNodes":
               configsToAdd.add(new Config("conf.contactPoints", conf.getValue()));
               configsToRemove.add(conf);
               break;
            case "port":
            case "protocolVersion":
            case "compression":
            case "useCredentials":
            case "qualifiedTableName":
            case "columnNames":
            case "username":
            case "password":
               configsToAdd.add(new Config("conf." + conf.getName(), conf.getValue()));
               configsToRemove.add(conf);
         }
      }

      configsToAdd.add(new Config("conf.batchType", Type.LOGGED));
      configsToAdd.add(new Config("conf.maxBatchSize", 65535));
      configs.addAll(configsToAdd);
      configs.removeAll(configsToRemove);
      return configs;
   }
}
