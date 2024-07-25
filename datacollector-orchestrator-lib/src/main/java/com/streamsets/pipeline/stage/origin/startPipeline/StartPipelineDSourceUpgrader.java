package com.streamsets.pipeline.stage.origin.startPipeline;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.Collectors;

public class StartPipelineDSourceUpgrader implements StageUpgrader {
   public List upgrade(List configs, StageUpgrader.Context context) throws StageException {
      switch (context.getFromVersion()) {
         case 1:
            upgradeV1ToV2(configs);
            return configs;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{context.getFromVersion()}));
      }
   }

   public static void upgradeV1ToV2(List configs) {
      configs.add(new Config("conf.taskName", "${uuid:uuid()}"));
      List configList = (List)configs.stream().filter((config) -> {
         return config.getName().equals("conf.pipelineIdConfigList");
      }).collect(Collectors.toList());
      if (!configList.isEmpty()) {
         List pipelineIdConfigList = (List)((Config)configList.get(0)).getValue();
         Iterator var3 = pipelineIdConfigList.iterator();

         while(var3.hasNext()) {
            LinkedHashMap pipelineIdConfig = (LinkedHashMap)var3.next();
            pipelineIdConfig.put("pipelineIdType", "ID");
         }
      }

   }
}
