package com.streamsets.pipeline.stage.origin.kinesis;

import com.amazonaws.services.kinesis.clientlibrary.lib.worker.InitialPositionInStream;
import com.google.common.base.Joiner;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.upgrade.DataFormatUpgradeHelper;
import com.streamsets.pipeline.stage.lib.aws.AWSKinesisUtil;
import com.streamsets.pipeline.stage.lib.kinesis.KinesisBaseUpgrader;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;

public class KinesisSourceUpgrader extends KinesisBaseUpgrader {
   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            this.upgradeV1toV2(configs);
            if (toVersion == 2) {
               break;
            }
         case 2:
            upgradeV2toV3(configs);
            if (toVersion == 3) {
               break;
            }
         case 3:
            upgradeV3toV4(configs);
            if (toVersion == 4) {
               break;
            }
         case 4:
            upgradeV4toV5(configs);
            if (toVersion == 5) {
               break;
            }
         case 5:
            configs = this.upgradeV5toV6(configs);
            if (toVersion == 6) {
               break;
            }
         case 6:
            this.upgradeV6toV7(configs);
            if (toVersion == 7) {
               break;
            }
         case 7:
            this.upgradeV7toV8(configs);
            if (toVersion == 8) {
               break;
            }
         case 8:
            if (toVersion == 9) {
            }
         case 9:
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private List upgradeV6toV7(List configs) {
      configs.add(new Config(Joiner.on(".").join("kinesisConfig", "leaseTable", new Object[]{"tags"}), Collections.emptyList()));
      configs.add(new Config("kinesisConfig.dataFormatConfig.preserveRootElement", false));
      return configs;
   }

   private void upgradeV1toV2(List configs) {
      this.upgradeToCommonConfigBeanV1(configs, "kinesisConfig");
      this.upgradeToConsumerConfigBeanV1(configs);
   }

   private void upgradeToConsumerConfigBeanV1(List configs) {
      Iterator var2 = configs.iterator();

      while(var2.hasNext()) {
         Config config = (Config)var2.next();
         switch (config.getName()) {
            case "applicationName":
            case "maxBatchSize":
            case "idleTimeBetweenReads":
            case "maxWaitTime":
            case "previewWaitTime":
               this.moveConfigToBean(config, "kinesisConfig");
         }
      }

      this.commitMove(configs);
      configs.add(new Config("kinesisConfig.initialPositionInStream", InitialPositionInStream.LATEST));
   }

   private static void upgradeV2toV3(List configs) {
      AWSKinesisUtil.renameAWSCredentialsConfigs(configs);
      configs.add(new Config("kinesisConfig.dataFormatConfig.csvSkipStartLines", 0));
   }

   private static void upgradeV3toV4(List configs) {
      configs.add(new Config("kinesisConfig.endpoint", ""));
   }

   private static void upgradeV4toV5(List configs) {
      DataFormatUpgradeHelper.ensureAvroSchemaExists(configs, "kinesisConfig.dataFormatConfig");
      DataFormatUpgradeHelper.upgradeAvroParserWithSchemaRegistrySupport(configs);
   }

   private List upgradeV5toV6(List configs) {
      configs.add(new Config("kinesisConfig.maxRecordProcessors", "${runtime:availableProcessors()}"));
      return (List)configs.stream().filter((c) -> {
         return !c.getName().endsWith("WaitTime");
      }).collect(Collectors.toList());
   }

   private void upgradeV7toV8(List configs) {
      this.updateCredentialMode(configs);
   }
}
