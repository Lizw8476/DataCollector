package com.streamsets.pipeline.stage.destination.kinesis;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.upgrade.DataFormatUpgradeHelper;
import com.streamsets.pipeline.stage.lib.aws.AwsRegion;
import com.streamsets.pipeline.stage.lib.kinesis.KinesisBaseUpgrader;
import java.util.List;

public class FirehoseTargetUpgrader extends KinesisBaseUpgrader {
   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            upgradeV1toV2(configs);
         case 2:
            upgradeV2toV3(configs);
         case 3:
            upgradeV3toV4(configs);
         case 4:
            this.upgradeV4toV5(configs);
            return configs;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }
   }

   private void upgradeV4toV5(List configs) {
      this.updateCredentialMode(configs);
   }

   private static void upgradeV3toV4(List configs) {
      String regionProperty = "kinesisConfig.region";

      for(int i = 0; i < configs.size(); ++i) {
         if (((Config)configs.get(i)).getName().equals(regionProperty) && "GovCloud".equals(((Config)configs.get(i)).getValue())) {
            configs.set(i, new Config(regionProperty, AwsRegion.US_GOV_WEST_1.name()));
         }
      }

   }

   private static void upgradeV2toV3(List configs) {
      DataFormatUpgradeHelper.upgradeAvroGeneratorWithSchemaRegistrySupport(configs);
   }

   private static void upgradeV1toV2(List configs) {
      configs.add(new Config("kinesisConfig.endpoint", ""));
   }
}
