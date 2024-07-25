package com.streamsets.pipeline.stage.destination.kafka;

import com.google.common.base.Joiner;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.upgrade.DataFormatUpgradeHelper;
import com.streamsets.pipeline.stage.destination.lib.ResponseType;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class KafkaTargetUpgrader implements StageUpgrader {
   private static final Joiner joiner = Joiner.on(".");

   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            this.upgradeV1ToV2(configs);
            if (toVersion == 2) {
               break;
            }
         case 2:
            upgradeV2ToV3(configs);
            if (toVersion == 3) {
               break;
            }
         case 3:
            this.upgradeV3ToV4(configs);
            if (toVersion == 4) {
            }
         case 4:
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private void upgradeV1ToV2(List configs) {
      List configsToRemove = new ArrayList();
      List configsToAdd = new ArrayList();
      Iterator var4 = configs.iterator();

      while(var4.hasNext()) {
         Config config = (Config)var4.next();
         switch (config.getName()) {
            case "dataFormat":
               configsToRemove.add(config);
               configsToAdd.add(new Config("kafkaConfigBean." + config.getName(), config.getValue()));
               break;
            case "metadataBrokerList":
            case "runtimeTopicResolution":
            case "topicExpression":
            case "topicWhiteList":
            case "topic":
            case "partitionStrategy":
            case "partition":
            case "singleMessagePerBatch":
            case "kafkaProducerConfigs":
               configsToRemove.add(config);
               configsToAdd.add(new Config("kafkaConfigBean.kafkaConfig." + config.getName(), config.getValue()));
               break;
            case "charset":
            case "csvFileFormat":
            case "csvHeader":
            case "csvReplaceNewLines":
            case "jsonMode":
            case "textFieldPath":
            case "textEmptyLineIfNull":
            case "avroSchema":
            case "includeSchema":
            case "binaryFieldPath":
               configsToRemove.add(config);
               configsToAdd.add(new Config("kafkaConfigBean.dataGeneratorFormatConfig." + config.getName(), config.getValue()));
         }
      }

      configs.removeAll(configsToRemove);
      configs.addAll(configsToAdd);
      configs.add(new Config("kafkaConfigBean.dataGeneratorFormatConfig.csvCustomDelimiter", '|'));
      configs.add(new Config("kafkaConfigBean.dataGeneratorFormatConfig.csvCustomEscape", '\\'));
      configs.add(new Config("kafkaConfigBean.dataGeneratorFormatConfig.csvCustomQuote", '"'));
      configs.add(new Config("kafkaConfigBean.dataGeneratorFormatConfig.avroCompression", "NULL"));
   }

   private static void upgradeV2ToV3(List configs) {
      List configsToRemove = new ArrayList();
      List configsToAdd = new ArrayList();
      Iterator var3 = configs.iterator();

      while(var3.hasNext()) {
         Config config = (Config)var3.next();
         if (config.getName().startsWith("kafkaConfigBean")) {
            configsToRemove.add(config);
            configsToAdd.add(new Config(config.getName().replace("kafkaConfigBean", "conf").replace("kafkaConfig.", ""), config.getValue()));
         }
      }

      configs.removeAll(configsToRemove);
      configs.addAll(configsToAdd);
      configs.add(new Config(joiner.join("conf", "keySerializer", new Object[0]), Serializer.STRING));
      configs.add(new Config(joiner.join("conf", "valueSerializer", new Object[0]), Serializer.DEFAULT));
      DataFormatUpgradeHelper.upgradeAvroGeneratorWithSchemaRegistrySupport(configs);
   }

   private void upgradeV3ToV4(List configs) {
      configs.add(new Config("responseConf.sendResponseToOrigin", false));
      configs.add(new Config("responseConf.responseType", ResponseType.SUCCESS_RECORDS));
   }
}
