package com.streamsets.datacollector.creation;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

public class RuleDefinitionsConfigUpgrader implements StageUpgrader {
   public List upgrade(List configs, StageUpgrader.Context context) throws StageException {
      switch (context.getFromVersion()) {
         case 0:
            this.upgradeV0ToV1(configs);
         case 1:
            this.upgradeV1ToV2(configs);
            return configs;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{context.getFromVersion()}));
      }
   }

   private void upgradeV0ToV1(List configs) {
      boolean found = false;
      Iterator var3 = configs.iterator();

      while(var3.hasNext()) {
         Config config = (Config)var3.next();
         if (config.getName().equals("webhookConfigs")) {
            found = true;
         }
      }

      if (!found) {
         configs.add(new Config("webhookConfigs", Collections.emptyList()));
      }

   }

   private void upgradeV1ToV2(List configs) {
      boolean found = false;
      Iterator var3 = configs.iterator();

      while(var3.hasNext()) {
         Config config = (Config)var3.next();
         if (config.getName().equals("emailIDs")) {
            found = true;
         }
      }

      if (!found) {
         configs.add(new Config("emailIDs", Collections.emptyList()));
      }

   }
}
