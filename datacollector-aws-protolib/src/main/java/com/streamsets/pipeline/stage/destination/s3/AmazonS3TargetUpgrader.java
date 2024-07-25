package com.streamsets.pipeline.stage.destination.s3;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.service.dataformats.DataFormatGeneratorService;
import com.streamsets.pipeline.config.upgrade.DataFormatUpgradeHelper;
import com.streamsets.pipeline.stage.lib.aws.AWSUtil;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;

public class AmazonS3TargetUpgrader implements StageUpgrader {
   public List upgrade(List configs, StageUpgrader.Context context) throws StageException {
      int fromVersion = context.getFromVersion();
      int toVersion = context.getToVersion();
      switch (fromVersion) {
         case 1:
            upgradeV1ToV2(configs);
            if (toVersion == 2) {
               break;
            }
         case 2:
            upgradeV2ToV3(configs);
            if (toVersion == 3) {
               break;
            }
         case 3:
            upgradeV3ToV4(configs);
            if (toVersion == 4) {
               break;
            }
         case 4:
            upgradeV4ToV5(configs);
            if (toVersion == 5) {
               break;
            }
         case 5:
            upgradeV5ToV6(configs);
            if (toVersion == 6) {
               break;
            }
         case 6:
            upgradeV6ToV7(configs);
            if (toVersion == 7) {
               break;
            }
         case 7:
            upgradeV7ToV8(configs);
            if (toVersion == 8) {
               break;
            }
         case 8:
            upgradeV8ToV9(configs);
            if (toVersion == 9) {
               break;
            }
         case 9:
            upgradeV9ToV10(configs);
            if (toVersion == 10) {
               break;
            }
         case 10:
            this.upgradeV10toV11(configs, context);
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private static void upgradeV8ToV9(List configs) {
      DataFormatUpgradeHelper.upgradeAvroGeneratorWithSchemaRegistrySupport(configs);
   }

   private static void upgradeV1ToV2(List configs) {
      List configsToRemove = new ArrayList();
      List configsToAdd = new ArrayList();
      Iterator var3 = configs.iterator();

      while(var3.hasNext()) {
         Config config = (Config)var3.next();
         switch (config.getName()) {
            case "s3TargetConfigBean.charset":
            case "s3TargetConfigBean.csvFileFormat":
            case "s3TargetConfigBean.csvHeader":
            case "s3TargetConfigBean.csvReplaceNewLines":
            case "s3TargetConfigBean.jsonMode":
            case "s3TargetConfigBean.textFieldPath":
            case "s3TargetConfigBean.textEmptyLineIfNull":
            case "s3TargetConfigBean.avroSchema":
            case "s3TargetConfigBean.binaryFieldPath":
               configsToRemove.add(config);
               configsToAdd.add(new Config("s3TargetConfigBean.dataGeneratorFormatConfig." + config.getName().substring(19), config.getValue()));
         }
      }

      configs.removeAll(configsToRemove);
      configs.addAll(configsToAdd);
      configs.add(new Config("s3TargetConfigBean.dataGeneratorFormatConfig.csvCustomDelimiter", '|'));
      configs.add(new Config("s3TargetConfigBean.dataGeneratorFormatConfig.csvCustomEscape", '\\'));
      configs.add(new Config("s3TargetConfigBean.dataGeneratorFormatConfig.csvCustomQuote", '"'));
   }

   private static void upgradeV2ToV3(List configs) {
      AWSUtil.renameAWSCredentialsConfigs(configs);
      configs.add(new Config("s3TargetConfigBean.dataGeneratorFormatConfig.avroCompression", "NULL"));
   }

   private static void upgradeV3ToV4(List configs) {
      List configsToRemove = new ArrayList();
      List configsToAdd = new ArrayList();
      Iterator var3 = configs.iterator();

      while(var3.hasNext()) {
         Config config = (Config)var3.next();
         switch (config.getName()) {
            case "s3TargetConfigBean.s3Config.folder":
               configsToAdd.add(new Config("s3TargetConfigBean.s3Config.commonPrefix", config.getValue()));
               configsToRemove.add(config);
         }
      }

      configs.addAll(configsToAdd);
      configs.removeAll(configsToRemove);
      configs.add(new Config("s3TargetConfigBean.partitionTemplate", ""));
   }

   private static void upgradeV4ToV5(List configs) {
      configs.add(new Config("s3TargetConfigBean.sseConfig.useSSE", false));
   }

   private static void upgradeV5ToV6(List configs) {
      configs.add(new Config("s3TargetConfigBean.timeZoneID", "UTC"));
      configs.add(new Config("s3TargetConfigBean.timeDriverTemplate", "${time:now()}"));
   }

   private static void upgradeV6ToV7(List configs) {
      List configsToRemove = new ArrayList();
      List configsToAdd = new ArrayList();
      Iterator var3 = configs.iterator();

      while(var3.hasNext()) {
         Config config = (Config)var3.next();
         switch (config.getName()) {
            case "s3TargetConfigBean.advancedConfig.useProxy":
            case "s3TargetConfigBean.advancedConfig.proxyHost":
            case "s3TargetConfigBean.advancedConfig.proxyPort":
            case "s3TargetConfigBean.advancedConfig.proxyUser":
            case "s3TargetConfigBean.advancedConfig.proxyPassword":
               configsToRemove.add(config);
               configsToAdd.add(new Config(config.getName().replace("advancedConfig", "proxyConfig"), config.getValue()));
         }
      }

      configs.removeAll(configsToRemove);
      configs.addAll(configsToAdd);
      configs.add(new Config("s3TargetConfigBean.tmConfig.threadPoolSize", 10));
      configs.add(new Config("s3TargetConfigBean.tmConfig.minimumUploadPartSize", 5242880));
      configs.add(new Config("s3TargetConfigBean.tmConfig.multipartUploadThreshold", 268435456));
   }

   private static void upgradeV7ToV8(List configs) {
      configs.add(new Config("s3TargetConfigBean.s3Config.endpoint", ""));
   }

   private static void upgradeV9ToV10(List configs) {
      List configsToRemove = new ArrayList();
      List configsToAdd = new ArrayList();
      Iterator var3 = configs.iterator();

      while(var3.hasNext()) {
         Config config = (Config)var3.next();
         if (config.getName().equals("s3TargetConfigBean.s3Config.bucket")) {
            configsToRemove.add(config);
            configsToAdd.add(new Config("s3TargetConfigBean.s3Config.bucketTemplate", config.getValue()));
         }
      }

      configs.addAll(configsToAdd);
      configs.removeAll(configsToRemove);
   }

   private void upgradeV10toV11(List configs, StageUpgrader.Context context) {
      List dataFormatConfigs = (List)configs.stream().filter((c) -> {
         return c.getName().startsWith("s3TargetConfigBean.dataGeneratorFormat") || c.getName().startsWith("s3TargetConfigBean.dataFormat");
      }).collect(Collectors.toList());
      configs.removeAll(dataFormatConfigs);
      String textFieldMissingAction = "s3TargetConfigBean.dataGeneratorFormatConfig.textFieldMissingAction";
      if (dataFormatConfigs.stream().noneMatch((c) -> {
         return "s3TargetConfigBean.dataGeneratorFormatConfig.textFieldMissingAction".equals(c.getName());
      })) {
         dataFormatConfigs.add(new Config("s3TargetConfigBean.dataGeneratorFormatConfig.textFieldMissingAction", "ERROR"));
      }

      dataFormatConfigs = (List)dataFormatConfigs.stream().map((c) -> {
         return new Config(c.getName().replace("s3TargetConfigBean.", ""), c.getValue());
      }).collect(Collectors.toList());
      context.registerService(DataFormatGeneratorService.class, dataFormatConfigs);
   }
}
