package com.streamsets.pipeline.stage.destination.couchbase;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class CouchbaseTargetUpgrader implements StageUpgrader {
   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            this.upgradeV1ToV2(configs);
            return configs;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }
   }

   private void upgradeV1ToV2(List configs) {
      List configsToRemove = new ArrayList();
      List configsToAdd = new ArrayList();
      Iterator var4 = configs.iterator();

      while(var4.hasNext()) {
         Config config = (Config)var4.next();
         switch (config.getName()) {
            case "config.URL":
               configsToAdd.add(new Config("config.couchbase.nodes", config.getValue()));
               configsToRemove.add(config);
               break;
            case "config.bucket":
               configsToAdd.add(new Config("config.couchbase.bucket", config.getValue()));
               configsToRemove.add(config);
               break;
            case "config.bucketPassword":
               configsToAdd.add(new Config("config.credentials.bucketPassword", config.getValue()));
               configsToRemove.add(config);
               break;
            case "config.version":
               if (config.getValue().equals("VERSION4")) {
                  configsToAdd.add(new Config("config.credentials.version", "BUCKET"));
               } else {
                  configsToAdd.add(new Config("config.credentials.version", "USER"));
               }

               configsToRemove.add(config);
               break;
            case "config.userName":
               configsToAdd.add(new Config("config.credentials.userName", config.getValue()));
               configsToRemove.add(config);
               break;
            case "config.userPassword":
               configsToAdd.add(new Config("config.credentials.userPassword", config.getValue()));
               configsToRemove.add(config);
               break;
            case "config.generateDocumentKey":
               configsToAdd.add(new Config("config.documentKeyEL", "${uuid:uuid()}"));
               configsToRemove.add(config);
               break;
            case "config.documentKey":
               configsToAdd.add(new Config("config.documentKeyEL", "${record:value('/" + config.getValue() + "')}"));
               configsToRemove.add(config);
         }
      }

      configs.addAll(configsToAdd);
      configs.removeAll(configsToRemove);
   }
}
