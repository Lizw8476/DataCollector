package com.streamsets.pipeline.stage.origin.jdbc;

import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.upgrade.UpgraderUtils;
import com.streamsets.pipeline.lib.jdbc.JdbcBaseUpgrader;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

public class JdbcSourceUpgrader extends JdbcBaseUpgrader {
   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            this.upgradeV1ToV2(configs);
         case 2:
            this.upgradeV2ToV3(configs);
         case 3:
            this.upgradeV3ToV4(configs);
         case 4:
            this.upgradeV4toV5(configs);
         case 5:
            this.upgradeV5toV6(configs);
         case 6:
            this.upgradeV6toV7(configs);
         case 7:
            this.upgradeV7toV8(configs);
         case 8:
            this.upgradeV8toV9(configs);
            if (toVersion == 9) {
               break;
            }
         case 9:
            this.upgradeV9toV10(configs);
            if (toVersion == 10) {
               break;
            }
         case 10:
         case 11:
            this.upgradeV11ToV12(configs);
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private void upgradeV3ToV4(List configs) {
      configs.add(new Config("maxBatchSize", 1000));
   }

   private void upgradeV1ToV2(List configs) {
      configs.add(new Config("txnIdColumnName", ""));
      configs.add(new Config("txnMaxSize", 10000));
   }

   private void upgradeV2ToV3(List configs) {
      configs.add(new Config("jdbcRecordType", "MAP"));
   }

   private void upgradeV4toV5(List configs) {
      configs.add(new Config("maxClobSize", 1000));
   }

   private void upgradeV5toV6(List configs) {
      this.upgradeToConfigBeanV1(configs);
   }

   private void upgradeV6toV7(List configs) {
      configs.add(new Config("createJDBCNsHeaders", false));
      configs.add(new Config("jdbcNsHeaderPrefix", "jdbc."));
   }

   private void upgradeV7toV8(List configs) {
      List configsToRemove = new ArrayList();
      List configsToAdd = new ArrayList();
      Set configsMoved = ImmutableSet.of("queryInterval", "maxBatchSize", "maxClobSize", "maxBlobSize");
      Iterator var5 = configs.iterator();

      while(var5.hasNext()) {
         Config config = (Config)var5.next();
         if (configsMoved.contains(config.getName())) {
            configsToRemove.add(config);
            configsToAdd.add(new Config("commonSourceConfigBean." + config.getName(), config.getValue()));
         }
      }

      configs.removeAll(configsToRemove);
      configs.addAll(configsToAdd);
   }

   private void upgradeV8toV9(List configs) {
      configs.add(new Config("disableValidation", false));
   }

   private void upgradeV9toV10(List configs) {
      UpgraderUtils.moveAllTo(configs, new String[]{"commonSourceConfigBean.queryInterval", "queryInterval"});
   }

   private void upgradeV11ToV12(List configs) {
      List configsToRemove = new ArrayList();
      Iterator var3 = configs.iterator();

      while(var3.hasNext()) {
         Config config = (Config)var3.next();
         if (config.getName().equals("jdbcRecordType")) {
            configsToRemove.add(config);
         }
      }

      configs.removeAll(configsToRemove);
   }
}
