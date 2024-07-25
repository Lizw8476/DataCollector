package com.streamsets.pipeline.stage.destination.kinesis;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.upgrade.DataFormatUpgradeHelper;
import com.streamsets.pipeline.stage.destination.lib.ResponseType;
import com.streamsets.pipeline.stage.lib.aws.AWSKinesisUtil;
import com.streamsets.pipeline.stage.lib.aws.AwsRegion;
import com.streamsets.pipeline.stage.lib.kinesis.KinesisBaseUpgrader;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class KinesisTargetUpgrader extends KinesisBaseUpgrader {
   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            this.upgradeV1toV2(configs);
         case 2:
            upgradeV2toV3(configs);
         case 3:
            upgradeV3toV4(configs);
         case 4:
            upgradeV4toV5(configs);
         case 5:
            upgradeV5toV6(configs);
         case 6:
            upgradeV6toV7(configs);
         case 7:
            upgradeV7toV8(configs);
         case 8:
            this.upgradeV8toV9(configs);
            return configs;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }
   }

   private static void upgradeV5toV6(List configs) {
      DataFormatUpgradeHelper.ensureAvroSchemaExists(configs, "kinesisConfig.dataFormatConfig");
      DataFormatUpgradeHelper.upgradeAvroGeneratorWithSchemaRegistrySupport(configs);
   }

   private void upgradeV1toV2(List configs) {
      this.upgradeToCommonConfigBeanV1(configs, "kinesisConfig");
      this.upgradeToProducerConfigBeanV1(configs);
   }

   private void upgradeToProducerConfigBeanV1(List configs) {
      Iterator var2 = configs.iterator();

      while(var2.hasNext()) {
         Config config = (Config)var2.next();
         switch (config.getName()) {
            case "partitionStrategy":
               this.moveConfigToBean(config, "kinesisConfig");
         }
      }

      this.commitMove(configs);
      configs.add(new Config("kinesisConfig.partitionExpression", "${0}"));
      configs.add(new Config("kinesisConfig.preserveOrdering", false));
      configs.add(new Config("kinesisConfig.producerConfigs", new ArrayList()));
   }

   private static void upgradeV2toV3(List configs) {
      AWSKinesisUtil.renameAWSCredentialsConfigs(configs);
      configs.add(new Config("kinesisConfig.dataFormatConfig.avroCompression", "NULL"));
   }

   private static void upgradeV3toV4(List configs) {
      Config roundRobinPartitioner = null;
      Iterator var2 = configs.iterator();

      while(var2.hasNext()) {
         Config config = (Config)var2.next();
         if ("kinesisConfig.partitionStrategy".equals(config.getName()) && PartitionStrategy.ROUND_ROBIN.toString().equals(config.getValue())) {
            roundRobinPartitioner = config;
         }
      }

      if (roundRobinPartitioner != null) {
         configs.remove(roundRobinPartitioner);
         configs.add(new Config("kinesisConfig.partitionStrategy", PartitionStrategy.RANDOM));
      }

   }

   private static void upgradeV4toV5(List configs) {
      configs.add(new Config("kinesisConfig.endpoint", ""));
   }

   private static void upgradeV6toV7(List configs) {
      configs.add(new Config("responseConf.sendResponseToOrigin", false));
      configs.add(new Config("responseConf.responseType", ResponseType.SUCCESS_RECORDS));
   }

   private static void upgradeV7toV8(List configs) {
      String regionProperty = "kinesisConfig.region";

      for(int i = 0; i < configs.size(); ++i) {
         if (((Config)configs.get(i)).getName().equals(regionProperty) && "GovCloud".equals(((Config)configs.get(i)).getValue())) {
            configs.set(i, new Config(regionProperty, AwsRegion.US_GOV_WEST_1.name()));
         }
      }

   }

   private void upgradeV8toV9(List configs) {
      this.updateCredentialMode(configs);
   }
}
