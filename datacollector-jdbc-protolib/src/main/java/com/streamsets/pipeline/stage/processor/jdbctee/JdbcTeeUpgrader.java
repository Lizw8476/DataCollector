package com.streamsets.pipeline.stage.processor.jdbctee;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.jdbc.JdbcBaseUpgrader;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class JdbcTeeUpgrader extends JdbcBaseUpgrader {
   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            this.upgradeV1toV2(configs);
            if (toVersion == 2) {
               break;
            }
         case 2:
            this.upgradeV2toV3(configs);
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private void upgradeV1toV2(List configs) {
      List configsToRemove = new ArrayList();
      List configsToAdd = new ArrayList();
      Iterator var4 = configs.iterator();

      while(var4.hasNext()) {
         Config config = (Config)var4.next();
         if (config.getName().equals("useMultiRowInsert")) {
            boolean val = (Boolean)config.getValue();
            configsToAdd.add(new Config("useMultiRowOp", val));
            configsToRemove.add(config);
            break;
         }
      }

      configs.addAll(configsToAdd);
      configs.removeAll(configsToRemove);
      configs.add(new Config("defaultOperation", "INSERT"));
      configs.add(new Config("unsupportedAction", "DISCARD"));
      configs.add(new Config("maxPrepStmtCache", -1));
   }

   private void upgradeV2toV3(List configs) {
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
}
