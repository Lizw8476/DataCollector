package com.streamsets.pipeline.stage.processor.parser;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.service.dataformats.DataFormatParserService;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.stage.common.DataFormatConfig;

import java.util.List;
import java.util.stream.Collectors;

public class DataParserUpgrader implements StageUpgrader {
   public List upgrade(List configs, StageUpgrader.Context context) throws StageException {
      switch (context.getFromVersion()) {
         case 1:
            this.upgradeV1ToV2(configs, context);
            return configs;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{context.getFromVersion()}));
      }
   }

   private void upgradeV1ToV2(List<Config> configs, StageUpgrader.Context context) {
      List<Config> dataFormatConfigs = configs.stream().filter((c) -> {
         return c.getName().startsWith("configs.dataFormat");
      }).collect(Collectors.toList());
      configs.removeAll(dataFormatConfigs);
      dataFormatConfigs = (List)dataFormatConfigs.stream().map((c) -> {
         return new Config(c.getName().replace("configs.", ""), c.getValue());
      }).collect(Collectors.toList());
      context.registerService(DataFormatParserService.class, dataFormatConfigs);
   }
}
