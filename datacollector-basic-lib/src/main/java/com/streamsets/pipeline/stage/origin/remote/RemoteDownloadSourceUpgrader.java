package com.streamsets.pipeline.stage.origin.remote;

import com.google.common.base.Joiner;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.upgrade.DataFormatUpgradeHelper;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class RemoteDownloadSourceUpgrader implements StageUpgrader {
   private static final String CONF = "conf";
   private static final String REMOTE_CONFIG = "remoteConfig";
   private static final Joiner joiner = Joiner.on(".");

   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            this.upgradeV1ToV2(configs);
            if (toVersion == 2) {
               break;
            }
         case 2:
            upgradeV2ToV3(configs);
            if (toVersion == 3) {
               break;
            }
         case 3:
            this.upgradeV3ToV4(configs);
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private void upgradeV3ToV4(List configs) {
      List configsToRemove = new ArrayList();
      List configsToAdd = new ArrayList();
      Iterator var4 = configs.iterator();

      while(var4.hasNext()) {
         Config config = (Config)var4.next();
         switch (config.getName()) {
            case "conf.remoteAddress":
            case "conf.auth":
            case "conf.username":
            case "conf.password":
            case "conf.privateKeyProvider":
            case "conf.privateKey":
            case "conf.privateKeyPlainText":
            case "conf.privateKeyPassphrase":
            case "conf.userDirIsRoot":
            case "conf.strictHostChecking":
            case "conf.knownHosts":
               configsToAdd.add(new Config(joiner.join("conf", "remoteConfig", new Object[]{config.getName().substring(5)}), config.getValue()));
               configsToRemove.add(config);
         }
      }

      configs.addAll(configsToAdd);
      configs.removeAll(configsToRemove);
   }

   private static void upgradeV2ToV3(List configs) {
      DataFormatUpgradeHelper.upgradeAvroParserWithSchemaRegistrySupport(configs);
   }

   private void upgradeV1ToV2(List configs) {
      String pollingInterval = joiner.join("conf", "pollInterval", new Object[0]);
      Config confToRemove = null;
      Iterator var4 = configs.iterator();

      while(var4.hasNext()) {
         Config conf = (Config)var4.next();
         if (conf.getName().equals(pollingInterval)) {
            confToRemove = conf;
         }
      }

      configs.remove(confToRemove);
   }
}
