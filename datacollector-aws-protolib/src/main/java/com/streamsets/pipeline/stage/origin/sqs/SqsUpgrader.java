package com.streamsets.pipeline.stage.origin.sqs;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.service.dataformats.DataFormatParserService;
import com.streamsets.pipeline.stage.lib.aws.AwsRegion;
import java.util.List;
import java.util.stream.Collectors;

public class SqsUpgrader implements StageUpgrader {
   public List upgrade(List configs, StageUpgrader.Context context) throws StageException {
      switch (context.getFromVersion()) {
         case 1:
            upgradeV1ToV2(configs, context);
         case 2:
            upgradeV2ToV3(configs);
            return configs;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{context.getFromVersion()}));
      }
   }

   private static void upgradeV1ToV2(List configs, StageUpgrader.Context context) {
      List dataFormatConfigs = (List)configs.stream().filter((c) -> {
         return c.getName().startsWith("sqsConfig.dataFormat");
      }).collect(Collectors.toList());
      configs.removeAll(dataFormatConfigs);
      dataFormatConfigs = (List)dataFormatConfigs.stream().map((c) -> {
         return new Config(c.getName().replace("sqsConfig.", ""), c.getValue());
      }).collect(Collectors.toList());
      context.registerService(DataFormatParserService.class, dataFormatConfigs);
   }

   private static void upgradeV2ToV3(List configs) {
      String regionProperty = "sqsConfig.region";

      for(int i = 0; i < configs.size(); ++i) {
         if (((Config)configs.get(i)).getName().equals(regionProperty) && "GovCloud".equals(((Config)configs.get(i)).getValue())) {
            configs.set(i, new Config(regionProperty, AwsRegion.US_GOV_WEST_1.name()));
         }
      }

   }
}
