package com.streamsets.pipeline.stage.destination.jdbc;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.jdbc.JDBCOperationType;
import com.streamsets.pipeline.lib.jdbc.JdbcBaseUpgrader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JdbcTargetUpgrader extends JdbcBaseUpgrader {
   private static final Logger LOG = LoggerFactory.getLogger(JdbcTargetUpgrader.class);

   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            this.upgradeV1toV2(configs);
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
            if (toVersion == 5) {
               break;
            }
         case 5:
            this.upgradeV5toV6(configs);
            if (toVersion == 6) {
               break;
            }
         case 6:
            this.upgradeV6toV7(configs);
            if (toVersion == 7) {
               break;
            }
         case 7:
         case 8:
         case 9:
            this.upgradeV8ToV9(configs);
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private void upgradeV4toV5(List configs) {
      LOG.info("Upgrading from 4 to 5");
      configs.add(new Config("maxPrepStmtParameters", -1));
   }

   private void upgradeV1toV2(List configs) {
      LOG.info("Upgrading from 1 to 2");
      configs.add(new Config("changeLogFormat", "NONE"));
      Config tableNameConfig = null;
      Iterator var3 = configs.iterator();

      Config config;
      while(var3.hasNext()) {
         config = (Config)var3.next();
         if (config.getName().equals("qualifiedTableName")) {
            tableNameConfig = config;
            break;
         }
      }

      if (null != tableNameConfig) {
         configs.add(new Config("tableName", tableNameConfig.getValue()));
         configs.remove(tableNameConfig);
      }

      var3 = configs.iterator();

      while(true) {
         do {
            if (!var3.hasNext()) {
               return;
            }

            config = (Config)var3.next();
         } while(!config.getName().equals("columnNames"));

         Iterator var5 = ((List)config.getValue()).iterator();

         while(var5.hasNext()) {
            HashMap columnName = (HashMap)var5.next();
            columnName.put("paramValue", "?");
         }
      }
   }

   private void upgradeV2toV3(List configs) {
      LOG.info("Upgrading from 2 to 3");
      configs.add(new Config("useMultiRowInsert", true));
   }

   private void upgradeV3toV4(List configs) {
      LOG.info("Upgrading from 3 to 4");
      this.upgradeToConfigBeanV1(configs);
      Config tableNameConfig = null;
      Config readOnlyConfig = null;
      Iterator var4 = configs.iterator();

      while(var4.hasNext()) {
         Config config = (Config)var4.next();
         if (config.getName().equals("tableName")) {
            tableNameConfig = config;
         }

         if (config.getName().equals("hikariConfigBean.readOnly")) {
            readOnlyConfig = config;
         }
      }

      if (null != tableNameConfig) {
         configs.add(new Config("tableNameTemplate", tableNameConfig.getValue()));
         configs.remove(tableNameConfig);
      }

      if (null != readOnlyConfig) {
         configs.remove(readOnlyConfig);
      }

   }

   private void upgradeV5toV6(List configs) {
      LOG.info("Upgrading from 5 to 5");
      configs.add(new Config("defaultOperation", "INSERT"));
      configs.add(new Config("unsupportedAction", "DISCARD"));
      configs.add(new Config("maxPrepStmtCache", -1));
   }

   private void upgradeV6toV7(List configs) {
      LOG.info("Upgrading from 6 to 7");
      Config maxPrepStmtCache = null;
      Iterator var3 = configs.iterator();

      while(var3.hasNext()) {
         Config config = (Config)var3.next();
         if (config.getName().equals("maxPrepStmtCache")) {
            maxPrepStmtCache = config;
            break;
         }
      }

      if (maxPrepStmtCache != null) {
         configs.remove(maxPrepStmtCache);
      }

   }

   private void upgradeV8ToV9(List configs) {
      LOG.info("Upgrading from 8 to 9");
      List configsToRemove = new ArrayList();
      List configsToAdd = new ArrayList();
      Iterator var4 = configs.iterator();

      while(var4.hasNext()) {
         Config config = (Config)var4.next();
         if (config.getName().equals("defaultOperation") && config.getValue() == null) {
            configsToRemove.add(config);
            configsToAdd.add(new Config(config.getName(), JDBCOperationType.INSERT));
         }
      }

      configs.removeAll(configsToRemove);
      configs.addAll(configsToAdd);
   }
}
