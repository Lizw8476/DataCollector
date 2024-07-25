package com.streamsets.pipeline.stage.origin.opcua;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class OpcUaClientSourceUpgrader implements StageUpgrader {
   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            this.upgradeV1ToV2(configs);
         case 2:
            this.upgradeV2ToV3(configs);
            return configs;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }
   }

   private void upgradeV1ToV2(List configs) {
      List configsToRemove = new ArrayList();
      Iterator var3 = configs.iterator();

      while(var3.hasNext()) {
         Config config = (Config)var3.next();
         switch (config.getName()) {
            case "conf.nodeIdFetchMode":
            case "conf.nodeIdConfigsFilePath":
               configsToRemove.add(config);
         }
      }

      configs.removeAll(configsToRemove);
      configs.add(new Config("conf.nodeIdFetchMode", "MANUAL"));
      configs.add(new Config("conf.nodeIdConfigsFilePath", "${runtime:loadResource('nodeIdConfigs.json', false)}"));
   }

   private void upgradeV2ToV3(List configs) {
      List configsToRemove = new ArrayList();
      Iterator var3 = configs.iterator();

      while(var3.hasNext()) {
         Config config = (Config)var3.next();
         switch (config.getName()) {
            case "conf.rootIdentifier":
            case "conf.rootIdentifierType":
            case "conf.rootNamespaceIndex":
            case "conf.refreshNodeIdsInterval":
            case "conf.sessionTimeoutMillis":
               configsToRemove.add(config);
         }
      }

      configs.removeAll(configsToRemove);
      configs.add(new Config("conf.rootIdentifier", ""));
      configs.add(new Config("conf.rootIdentifierType", "NUMERIC"));
      configs.add(new Config("conf.rootNamespaceIndex", 0));
      configs.add(new Config("conf.refreshNodeIdsInterval", 3600));
      configs.add(new Config("conf.sessionTimeoutMillis", 120000));
   }
}
