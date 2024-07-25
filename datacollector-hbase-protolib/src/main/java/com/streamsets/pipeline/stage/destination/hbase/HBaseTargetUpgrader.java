package com.streamsets.pipeline.stage.destination.hbase;

import com.google.common.base.Joiner;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class HBaseTargetUpgrader implements StageUpgrader {
   private static final String HBASE_CONNECTION_CONFIG = "hBaseConnectionConfig";
   private static final Joiner joiner = Joiner.on(".");
   private static final String ZOOKEEPER_QUORUM = "zookeeperQuorum";
   private static final String CLIENT_PORT = "clientPort";
   private static final String ZOOKEEPER_PARENT_ZNODE_OLD = "zookeeperParentZnode";
   private static final String ZOOKEEPER_PARENT_ZNODE = "hBaseConnectionConfig.zookeeperParentZNode";
   private static final String TABLE_NAME = "tableName";
   private static final String KERBEROS_AUTH = "kerberosAuth";
   private static final String HBASE_USER = "hbaseUser";
   private static final String HBASE_CONF_DIR = "hbaseConfDir";
   private static final String HBASE_CONFIGS = "hbaseConfigs";
   private static final String VALIDATE_TABLE_EXISTENCE = "validateTableExistence";
   private final List configsToRemove = new ArrayList();
   private final List configsToAdd = new ArrayList();

   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            this.upgradeV1ToV2(configs);
            if (toVersion == 2) {
               break;
            }
         case 2:
            upgradeV2toV3(configs);
            if (toVersion == 3) {
               break;
            }
         case 3:
            upgradeV3toV4(configs);
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private void upgradeV1ToV2(List configs) {
      Iterator var2 = configs.iterator();

      while(var2.hasNext()) {
         Config config = (Config)var2.next();
         switch (config.getName()) {
            case "zookeeperQuorum":
            case "clientPort":
            case "zookeeperParentZnode":
            case "tableName":
            case "kerberosAuth":
            case "hbaseUser":
            case "hbaseConfDir":
            case "hbaseConfigs":
               this.configsToAdd.add(new Config(joiner.join("hBaseConnectionConfig", config.getName(), new Object[0]), config.getValue()));
               this.configsToRemove.add(config);
         }
      }

      configs.addAll(this.configsToAdd);
      configs.removeAll(this.configsToRemove);
   }

   private static void upgradeV2toV3(List configs) {
      Config oldZnodeConfig = null;
      Iterator var2 = configs.iterator();

      while(var2.hasNext()) {
         Config config = (Config)var2.next();
         if (config.getName().contains("zookeeperParentZnode")) {
            oldZnodeConfig = config;
            break;
         }
      }

      if (oldZnodeConfig != null) {
         configs.add(new Config("hBaseConnectionConfig.zookeeperParentZNode", oldZnodeConfig.getValue()));
         configs.remove(oldZnodeConfig);
      }

   }

   private static void upgradeV3toV4(List configs) {
      configs.add(new Config("validateTableExistence", true));
   }
}
