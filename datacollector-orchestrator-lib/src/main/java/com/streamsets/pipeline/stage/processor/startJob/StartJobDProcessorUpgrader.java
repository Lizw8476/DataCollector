package com.streamsets.pipeline.stage.processor.startJob;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.Collectors;

public class StartJobDProcessorUpgrader implements StageUpgrader {
   public List upgrade(List configs, StageUpgrader.Context context) throws StageException {
      switch (context.getFromVersion()) {
         case 1:
            this.upgradeV1ToV2(configs);
            return configs;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{context.getFromVersion()}));
      }
   }

   private void upgradeV1ToV2(List configs) {
      configs.add(new Config("conf.taskName", "${uuid:uuid()}"));
      List configList = (List)configs.stream().filter((config) -> {
         return config.getName().equals("conf.jobIdConfigList");
      }).collect(Collectors.toList());
      if (!configList.isEmpty()) {
         List jobIdConfigList = (List)((Config)configList.get(0)).getValue();
         Iterator var4 = jobIdConfigList.iterator();

         while(var4.hasNext()) {
            LinkedHashMap jobIdConfig = (LinkedHashMap)var4.next();
            jobIdConfig.put("jobIdType", "ID");
         }
      }

   }
}
