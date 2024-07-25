package com.streamsets.pipeline.stage.destination.hive.queryexecutor;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

public class HiveQueryExecutorUpgrader implements StageUpgrader {
   static final String HIVE_QUERY_EXECUTOR_CONFIG_PREFIX = "config.";
   static final String STOP_ON_QUERY_FAILURE = "stopOnQueryFailure";
   static final String QUERY = "query";
   static final String QUERIES = "queries";

   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            this.upgradeV1ToV2(configs);
            if (toVersion == 2) {
            }
         default:
            return configs;
      }
   }

   private void upgradeV1ToV2(List configs) {
      List configsToAdd = new ArrayList();
      List configsToRemove = new ArrayList();
      configsToAdd.add(new Config("config.stopOnQueryFailure", true));
      Iterator var4 = configs.iterator();

      while(var4.hasNext()) {
         Config config = (Config)var4.next();
         if (config.getName().equals("config.query")) {
            configsToRemove.add(config);
            String query = (String)config.getValue();
            configsToAdd.add(new Config("config.queries", Collections.singletonList(query)));
         }
      }

      configs.removeAll(configsToRemove);
      configs.addAll(configsToAdd);
   }
}
