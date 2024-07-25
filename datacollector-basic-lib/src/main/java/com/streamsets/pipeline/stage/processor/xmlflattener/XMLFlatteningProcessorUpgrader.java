package com.streamsets.pipeline.stage.processor.xmlflattener;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.List;

public class XMLFlatteningProcessorUpgrader implements StageUpgrader {
   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            this.v1ToV2(configs);
            if (toVersion == 2) {
               break;
            }
         case 2:
            this.v2ToV3(configs);
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private void v1ToV2(List configs) {
      configs.add(new Config("keepOriginalFields", true));
      configs.add(new Config("newFieldOverwrites", false));
   }

   private void v2ToV3(List configs) {
      configs.add(new Config("outputField", ""));
   }
}
