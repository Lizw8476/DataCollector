package com.streamsets.pipeline.stage.origin.s3;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.service.dataformats.DataFormatParserService;
import com.streamsets.pipeline.config.upgrade.DataFormatUpgradeHelper;
import com.streamsets.pipeline.stage.lib.aws.AWSUtil;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;

public class AmazonS3SourceUpgrader implements StageUpgrader {
   public List upgrade(List configs, StageUpgrader.Context context) throws StageException {
      switch (context.getFromVersion()) {
         case 1:
            upgradeV1ToV2(configs);
         case 2:
            upgradeV2ToV3(configs);
         case 3:
            upgradeV3ToV4(configs);
         case 4:
            upgradeV4ToV5(configs);
         case 5:
            upgradeV5ToV6(configs);
         case 6:
            upgradeV6ToV7(configs);
         case 7:
            upgradeV7ToV8(configs);
         case 8:
            upgradeV8ToV9(configs);
         case 9:
            upgradeV9ToV10(configs, context);
         case 10:
            upgradeV10ToV11(configs);
            return configs;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{context.getFromVersion()}));
      }
   }

   private static void upgradeV1ToV2(List configs) {
      configs.add(new Config("s3ConfigBean.advancedConfig.useProxy", false));
      configs.add(new Config("s3ConfigBean.advancedConfig.proxyHost", ""));
      configs.add(new Config("s3ConfigBean.advancedConfig.proxyPort", 0));
      configs.add(new Config("s3ConfigBean.advancedConfig.proxyUser", ""));
      configs.add(new Config("s3ConfigBean.advancedConfig.proxyPassword", ""));
      configs.add(new Config("s3ConfigBean.dataFormatConfig.compression", "NONE"));
      configs.add(new Config("s3ConfigBean.dataFormatConfig.filePatternInArchive", "*"));
      configs.add(new Config("s3ConfigBean.dataFormatConfig.csvSkipStartLines", 0));
   }

   private static void upgradeV2ToV3(List configs) {
      AWSUtil.renameAWSCredentialsConfigs(configs);
   }

   private static void upgradeV3ToV4(List configs) {
      List configsToRemove = new ArrayList();
      List configsToAdd = new ArrayList();
      Iterator var3 = configs.iterator();

      while(var3.hasNext()) {
         Config config = (Config)var3.next();
         switch (config.getName()) {
            case "s3ConfigBean.s3Config.folder":
               configsToAdd.add(new Config("s3ConfigBean.s3Config.commonPrefix", config.getValue()));
               configsToRemove.add(config);
               break;
            case "s3ConfigBean.s3FileConfig.filePattern":
               configsToAdd.add(new Config("s3ConfigBean.s3FileConfig.prefixPattern", config.getValue()));
               configsToRemove.add(config);
               break;
            case "s3ConfigBean.errorConfig.errorFolder":
               configsToAdd.add(new Config("s3ConfigBean.errorConfig.errorPrefix", config.getValue()));
               configsToRemove.add(config);
               break;
            case "s3ConfigBean.errorConfig.archivingOption":
               if ("MOVE_TO_DIRECTORY".equals(config.getValue())) {
                  configsToAdd.add(new Config("s3ConfigBean.errorConfig.archivingOption", "MOVE_TO_PREFIX"));
                  configsToRemove.add(config);
               }
               break;
            case "s3ConfigBean.postProcessingConfig.postProcessFolder":
               configsToAdd.add(new Config("s3ConfigBean.postProcessingConfig.postProcessPrefix", config.getValue()));
               configsToRemove.add(config);
               break;
            case "s3ConfigBean.postProcessingConfig.archivingOption":
               if ("MOVE_TO_DIRECTORY".equals(config.getValue())) {
                  configsToAdd.add(new Config("s3ConfigBean.postProcessingConfig.archivingOption", "MOVE_TO_PREFIX"));
                  configsToRemove.add(config);
               }
         }
      }

      configs.addAll(configsToAdd);
      configs.removeAll(configsToRemove);
   }

   private static void upgradeV4ToV5(List configs) {
      List configsToRemove = new ArrayList();
      List configsToAdd = new ArrayList();
      Iterator var3 = configs.iterator();

      while(var3.hasNext()) {
         Config config = (Config)var3.next();
         switch (config.getName()) {
            case "s3ConfigBean.advancedConfig.useProxy":
            case "s3ConfigBean.advancedConfig.proxyHost":
            case "s3ConfigBean.advancedConfig.proxyPort":
            case "s3ConfigBean.advancedConfig.proxyUser":
            case "s3ConfigBean.advancedConfig.proxyPassword":
               configsToRemove.add(config);
               configsToAdd.add(new Config(config.getName().replace("advancedConfig", "proxyConfig"), config.getValue()));
         }
      }

      configs.removeAll(configsToRemove);
      configs.addAll(configsToAdd);
   }

   private static void upgradeV5ToV6(List configs) {
      configs.add(new Config("s3ConfigBean.s3FileConfig.objectOrdering", ObjectOrdering.TIMESTAMP));
   }

   private static void upgradeV6ToV7(List configs) {
      configs.add(new Config("s3ConfigBean.s3Config.endpoint", ""));
   }

   private static void upgradeV7ToV8(List configs) {
      DataFormatUpgradeHelper.upgradeAvroParserWithSchemaRegistrySupport(configs);
   }

   private static void upgradeV8ToV9(List configs) {
      configs.add(new Config("s3ConfigBean.sseConfig.useCustomerSSEKey", false));
   }

   private static void upgradeV9ToV10(List configs, StageUpgrader.Context context) {
      List dataFormatConfigs = (List)configs.stream().filter((c) -> {
         return c.getName().startsWith("s3ConfigBean.dataFormat");
      }).collect(Collectors.toList());
      configs.removeAll(dataFormatConfigs);
      if (dataFormatConfigs.stream().noneMatch((c) -> {
         return c.getName().contains("useCustomDelimiter");
      })) {
         dataFormatConfigs.add(new Config("s3ConfigBean.dataFormatConfig.useCustomDelimiter", false));
      }

      dataFormatConfigs = (List)dataFormatConfigs.stream().map((c) -> {
         return new Config(c.getName().replace("s3ConfigBean.", ""), c.getValue());
      }).collect(Collectors.toList());
      context.registerService(DataFormatParserService.class, dataFormatConfigs);
   }

   private static void upgradeV10ToV11(List configs) {
      configs.add(new Config("s3ConfigBean.numberOfThreads", 1));
   }
}
