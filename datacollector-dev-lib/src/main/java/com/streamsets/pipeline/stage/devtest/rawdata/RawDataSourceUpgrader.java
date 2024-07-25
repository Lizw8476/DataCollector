package com.streamsets.pipeline.stage.devtest.rawdata;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.service.dataformats.DataFormatParserService;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;

public class RawDataSourceUpgrader implements StageUpgrader {
   public List upgrade(List configs, StageUpgrader.Context context) throws StageException {
      switch (context.getFromVersion()) {
         case 1:
            upgradeV1ToV2(configs);
            if (context.getToVersion() == 2) {
               break;
            }
         case 2:
            upgradeV2ToV3(configs, context);
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{context.getFromVersion()}));
      }

      return configs;
   }

   private static void upgradeV1ToV2(List<Config> configs) {
      List toRemove = new ArrayList();
      Iterator var2 = configs.iterator();

      while(var2.hasNext()) {
         Config config = (Config)var2.next();
         if (config.getName().contains("schemaInMessage")) {
            toRemove.add(config);
         } else if (config.getName().contains("avro")) {
            toRemove.add(config);
         }
      }

      if (configs.stream().noneMatch((c) -> {
         return c.getName().equals("dataFormatConfig.compression");
      })) {
         configs.add(new Config("dataFormatConfig.compression", "NONE"));
      }

      configs.removeAll(toRemove);
   }

   private static void upgradeV2ToV3(List<Config> configs, StageUpgrader.Context context) {
      List dataFormatConfigs = (List)configs.stream().filter((c) -> {
         return c.getName().startsWith("dataFormat");
      }).collect(Collectors.toList());
      configs.removeAll(dataFormatConfigs);
      context.registerService(DataFormatParserService.class, dataFormatConfigs);
   }
}
