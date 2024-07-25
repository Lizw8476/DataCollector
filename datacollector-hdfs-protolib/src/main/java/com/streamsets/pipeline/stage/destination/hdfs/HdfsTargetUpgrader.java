package com.streamsets.pipeline.stage.destination.hdfs;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.upgrade.DataFormatUpgradeHelper;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class HdfsTargetUpgrader implements StageUpgrader {
   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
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
         case 4:
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private static void upgradeV3ToV4(List configs) {
      DataFormatUpgradeHelper.upgradeAvroGeneratorWithSchemaRegistrySupport(configs);
   }

   private static void upgradeV1ToV2(List configs) {
      List configsToRemove = new ArrayList();
      List configsToAdd = new ArrayList();
      Iterator var3 = configs.iterator();

      while(var3.hasNext()) {
         Config config = (Config)var3.next();
         switch (config.getName()) {
            case "dataFormat":
               configsToRemove.add(config);
               configsToAdd.add(new Config("hdfsTargetConfigBean." + config.getName(), config.getValue()));
               break;
            case "hdfsUri":
            case "hdfsUser":
            case "hdfsKerberos":
            case "hdfsConfDir":
            case "hdfsConfigs":
            case "uniquePrefix":
            case "dirPathTemplate":
            case "timeZoneID":
            case "timeDriver":
            case "maxRecordsPerFile":
            case "maxFileSize":
            case "compression":
            case "otherCompression":
            case "fileType":
            case "keyEl":
            case "seqFileCompressionType":
            case "lateRecordsLimit":
            case "lateRecordsAction":
            case "lateRecordsDirPathTemplate":
               configsToRemove.add(config);
               configsToAdd.add(new Config("hdfsTargetConfigBean." + config.getName(), config.getValue()));
               break;
            case "charset":
            case "csvFileFormat":
            case "csvHeader":
            case "csvReplaceNewLines":
            case "jsonMode":
            case "textFieldPath":
            case "textEmptyLineIfNull":
            case "avroSchema":
            case "binaryFieldPath":
               configsToRemove.add(config);
               configsToAdd.add(new Config("hdfsTargetConfigBean.dataGeneratorFormatConfig." + config.getName(), config.getValue()));
         }
      }

      configs.removeAll(configsToRemove);
      configs.addAll(configsToAdd);
      configs.add(new Config("hdfsTargetConfigBean.dataGeneratorFormatConfig.csvCustomDelimiter", '|'));
      configs.add(new Config("hdfsTargetConfigBean.dataGeneratorFormatConfig.csvCustomEscape", '\\'));
      configs.add(new Config("hdfsTargetConfigBean.dataGeneratorFormatConfig.csvCustomQuote", '"'));
      configs.add(new Config("hdfsTargetConfigBean.dataGeneratorFormatConfig.avroCompression", "NULL"));
   }

   private static void upgradeV2ToV3(List configs) {
      String propertyName = "hdfsTargetConfigBean.idleTimeout";
      boolean found = false;
      Iterator var3 = configs.iterator();

      while(var3.hasNext()) {
         Config config = (Config)var3.next();
         if ("hdfsTargetConfigBean.idleTimeout".equals(config.getName())) {
            found = true;
            break;
         }
      }

      if (!found) {
         configs.add(new Config("hdfsTargetConfigBean.idleTimeout", "-1"));
      }

      configs.add(new Config("hdfsTargetConfigBean.dirPathTemplateInHeader", false));
      configs.add(new Config("hdfsTargetConfigBean.rollIfHeader", false));
      configs.add(new Config("hdfsTargetConfigBean.rollHeaderName", "roll"));
   }
}
