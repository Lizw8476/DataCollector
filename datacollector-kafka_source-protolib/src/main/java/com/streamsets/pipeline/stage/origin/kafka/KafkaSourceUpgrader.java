package com.streamsets.pipeline.stage.origin.kafka;

import com.google.common.base.Joiner;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.upgrade.DataFormatUpgradeHelper;
import com.streamsets.pipeline.lib.kafka.KafkaAutoOffsetReset;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class KafkaSourceUpgrader implements StageUpgrader {
   private static final String CONF = "kafkaConfigBean";
   private static final String DATA_FORMAT_CONFIG = "dataFormatConfig";
   private static final Joiner joiner = Joiner.on(".");
   private final List configsToRemove = new ArrayList();
   private final List configsToAdd = new ArrayList();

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
            this.upgradeV3ToV4(configs);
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
            }
         case 7:
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private static void upgradeV1ToV2(List configs) {
      configs.add(new Config("csvCustomDelimiter", '|'));
      configs.add(new Config("csvCustomEscape", '\\'));
      configs.add(new Config("csvCustomQuote", '"'));
      configs.add(new Config("csvRecordType", "LIST"));
   }

   private static void upgradeV2ToV3(List configs) {
      configs.add(new Config("csvSkipStartLines", 0));
   }

   private void upgradeV3ToV4(List configs) {
      Iterator var2 = configs.iterator();

      while(var2.hasNext()) {
         Config config = (Config)var2.next();
         switch (config.getName()) {
            case "dataFormat":
            case "metadataBrokerList":
            case "zookeeperConnect":
            case "consumerGroup":
            case "topic":
            case "produceSingleRecordPerMessage":
            case "maxBatchSize":
            case "maxWaitTime":
            case "kafkaConsumerConfigs":
               this.configsToAdd.add(new Config(joiner.join("kafkaConfigBean", config.getName(), new Object[0]), config.getValue()));
               this.configsToRemove.add(config);
               break;
            case "charset":
            case "removeCtrlChars":
            case "textMaxLineLen":
            case "jsonContent":
            case "jsonMaxObjectLen":
            case "csvFileFormat":
            case "csvHeader":
            case "csvMaxObjectLen":
            case "csvCustomDelimiter":
            case "csvCustomEscape":
            case "csvCustomQuote":
            case "csvRecordType":
            case "csvSkipStartLines":
            case "xmlRecordElement":
            case "xmlMaxObjectLen":
            case "logMode":
            case "logMaxObjectLen":
            case "retainOriginalLine":
            case "customLogFormat":
            case "regex":
            case "fieldPathsToGroupName":
            case "grokPatternDefinition":
            case "grokPattern":
            case "onParseError":
            case "maxStackTraceLines":
            case "enableLog4jCustomLogFormat":
            case "log4jCustomLogFormat":
            case "schemaInMessage":
            case "avroSchema":
            case "binaryMaxObjectLen":
            case "protoDescriptorFile":
            case "messageType":
               this.configsToAdd.add(new Config(joiner.join("kafkaConfigBean", "dataFormatConfig", new Object[]{config.getName()}), config.getValue()));
               this.configsToRemove.add(config);
         }
      }

      configs.addAll(this.configsToAdd);
      configs.removeAll(this.configsToRemove);
   }

   private static void upgradeV4ToV5(List configs) {
      configs.add(new Config(joiner.join("kafkaConfigBean", "keyDeserializer", new Object[0]), Deserializer.STRING));
      configs.add(new Config(joiner.join("kafkaConfigBean", "valueDeserializer", new Object[0]), Deserializer.DEFAULT));
      DataFormatUpgradeHelper.ensureAvroSchemaExists(configs, joiner.join("kafkaConfigBean", "dataFormatConfig", new Object[0]));
      DataFormatUpgradeHelper.upgradeAvroParserWithSchemaRegistrySupport(configs);
   }

   private static void upgradeV5ToV6(List configs) {
      configs.add(new Config(joiner.join("kafkaConfigBean", "timestampsEnabled", new Object[0]), false));
   }

   private static void upgradeV6ToV7(List configs) {
      String autoOffsetReset = "null";
      Iterator var2 = configs.iterator();

      while(var2.hasNext()) {
         Config config = (Config)var2.next();
         if ("kafkaConsumerConfigs".equals(config.getName())) {
            Map kafkaConsumerConfigs = (Map)config.getValue();
            autoOffsetReset = (String)kafkaConsumerConfigs.remove("auto.offset.reset");
         }
      }

      switch (autoOffsetReset) {
         case "earliest":
            configs.add(new Config(joiner.join("kafkaConfigBean", "kafkaAutoOffsetReset", new Object[0]), KafkaAutoOffsetReset.EARLIEST));
            break;
         case "latest":
            configs.add(new Config(joiner.join("kafkaConfigBean", "kafkaAutoOffsetReset", new Object[0]), KafkaAutoOffsetReset.LATEST));
            break;
         case "none":
            configs.add(new Config(joiner.join("kafkaConfigBean", "kafkaAutoOffsetReset", new Object[0]), KafkaAutoOffsetReset.NONE));
            break;
         default:
            configs.add(new Config(joiner.join("kafkaConfigBean", "kafkaAutoOffsetReset", new Object[0]), KafkaAutoOffsetReset.EARLIEST));
      }

      configs.add(new Config(joiner.join("kafkaConfigBean", "timestampToSearchOffsets", new Object[0]), 0));
   }
}
