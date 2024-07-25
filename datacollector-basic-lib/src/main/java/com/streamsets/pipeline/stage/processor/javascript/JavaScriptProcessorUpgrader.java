package com.streamsets.pipeline.stage.processor.javascript;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class JavaScriptProcessorUpgrader implements StageUpgrader {
   List configsToRemove = new ArrayList();
   List configsToAdd = new ArrayList();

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
      Iterator var2 = configs.iterator();

      while(var2.hasNext()) {
         Config config = (Config)var2.next();
         if ("script".equals(config.getName())) {
            String script = (String)config.getValue();
            script = script.replaceAll("out\\.write", "output.write");
            script = script.replaceAll("err\\.write", "error.write");
            this.configsToAdd.add(new Config(config.getName(), script));
            this.configsToRemove.add(config);
            break;
         }
      }

      configs.removeAll(this.configsToRemove);
      configs.addAll(this.configsToAdd);
   }

   private void upgradeV2ToV3(List configs) {
      configs.add(new Config("scriptRecordType", "NATIVE_OBJECTS"));
   }
}
