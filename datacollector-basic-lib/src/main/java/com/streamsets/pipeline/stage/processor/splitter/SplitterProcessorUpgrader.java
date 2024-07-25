package com.streamsets.pipeline.stage.processor.splitter;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class SplitterProcessorUpgrader implements StageUpgrader {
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
      String separator = "";
      Iterator var4 = configs.iterator();

      while(var4.hasNext()) {
         Config config = (Config)var4.next();
         switch (config.getName()) {
            case "separator":
               configsToRemove.add(config);
               separator = config.getValue().toString();
         }
      }

      configs.removeAll(configsToRemove);
      if (separator.matches("[\\.\\$\\|\\(\\)\\[\\{\\^\\?\\*\\+\\\\]")) {
         separator = "\\" + separator;
      } else if (separator.equals(" ")) {
         separator = "[ ]";
      }

      configs.add(new Config("separator", separator));
   }
}
