package com.streamsets.pipeline.stage.origin.hdfs.cluster;

import com.google.common.base.Joiner;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.upgrade.DataFormatUpgradeHelper;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class ClusterHdfsSourceUpgrader implements StageUpgrader {
   private static final String CONF = "clusterHDFSConfigBean";
   private static final String DATA_FORMAT_CONFIG = "dataFormatConfig";
   private static final Joiner joiner = Joiner.on(".");
   private final List configsToRemove = new ArrayList();
   private final List configsToAdd = new ArrayList();

   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            this.upgradeV1ToV2(configs);
            if (toVersion == 2) {
               break;
            }
         case 2:
            this.upgradeV2ToV3(configs);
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
         case 5:
            this.upgradeV5ToV6(configs);
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private void upgradeV5ToV6(List configs) {
      configs.add(new Config(joiner.join("clusterHDFSConfigBean", "awsAccessKey", new Object[0]), ""));
      configs.add(new Config(joiner.join("clusterHDFSConfigBean", "awsSecretKey", new Object[0]), ""));
   }

   private static void upgradeV4ToV5(List configs) {
      DataFormatUpgradeHelper.upgradeAvroParserWithSchemaRegistrySupport(configs);
   }

   private void upgradeV1ToV2(List configs) {
      configs.add(new Config("csvRecordType", "LIST"));
      configs.add(new Config("avroSchema", null));
      configs.add(new Config("csvFileFormat", "CSV"));
      configs.add(new Config("csvHeader", "NO_HEADER"));
      configs.add(new Config("csvMaxObjectLen", 1024));
      configs.add(new Config("csvCustomDelimiter", "|"));
      configs.add(new Config("csvCustomEscape", "\\"));
      configs.add(new Config("csvCustomQuote", "\""));
   }

   private void upgradeV2ToV3(List configs) {
      configs.add(new Config("csvSkipStartLines", 0));
   }

   private void upgradeV3ToV4(List configs) {
      Iterator var2 = configs.iterator();

      while(var2.hasNext()) {
         Config config = (Config)var2.next();
         switch (config.getName()) {
            case "dataFormat":
            case "hdfsUri":
            case "hdfsDirLocations":
            case "hdfsKerberos":
            case "hdfsConfDir":
            case "hdfsUser":
            case "hdfsConfigs":
            case "recursive":
            case "produceSingleRecordPerMessage":
               this.configsToAdd.add(new Config(joiner.join("clusterHDFSConfigBean", config.getName(), new Object[0]), config.getValue()));
               this.configsToRemove.add(config);
               break;
            case "avroSchema":
            case "textMaxLineLen":
            case "jsonMaxObjectLen":
            case "logMaxObjectLen":
            case "logMode":
            case "retainOriginalLine":
            case "customLogFormat":
            case "regex":
            case "fieldPathsToGroupName":
            case "grokPatternDefinition":
            case "grokPattern":
            case "enableLog4jCustomLogFormat":
            case "log4jCustomLogFormat":
            case "csvFileFormat":
            case "csvHeader":
            case "csvMaxObjectLen":
            case "csvCustomDelimiter":
            case "csvCustomEscape":
            case "csvCustomQuote":
            case "csvRecordType":
            case "csvSkipStartLines":
               this.configsToAdd.add(new Config(joiner.join("clusterHDFSConfigBean", "dataFormatConfig", new Object[]{config.getName()}), config.getValue()));
               this.configsToRemove.add(config);
         }
      }

      configs.addAll(this.configsToAdd);
      configs.removeAll(this.configsToRemove);
   }
}
