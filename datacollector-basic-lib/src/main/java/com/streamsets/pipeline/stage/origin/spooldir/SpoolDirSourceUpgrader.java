package com.streamsets.pipeline.stage.origin.spooldir;

import com.google.common.base.Joiner;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.Compression;
import com.streamsets.pipeline.config.upgrade.DataFormatUpgradeHelper;
import com.streamsets.pipeline.lib.dirspooler.filesystem.FileOrdering;
import com.streamsets.pipeline.lib.dirspooler.filesystem.PathMatcherMode;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class SpoolDirSourceUpgrader implements StageUpgrader {
   private static final String CONF = "conf";
   private static final String DATA_FORMAT_CONFIG = "dataFormatConfig";
   private static final String FILE_COMPRESSION = "fileCompression";
   private static final String ALLOW_LATE_DIRECTORY = "allowLateDirectory";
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
            this.upgradeV4ToV5(configs);
            if (toVersion == 5) {
               break;
            }
         case 5:
            this.upgradeV5ToV6(configs);
            if (toVersion == 6) {
               break;
            }
         case 6:
            this.upgradeV6ToV7(configs);
            if (toVersion == 7) {
               break;
            }
         case 7:
            this.upgradeV7ToV8(configs);
            if (toVersion == 8) {
               break;
            }
         case 8:
            this.upgradeV8ToV9(configs);
            if (toVersion == 9) {
               break;
            }
         case 9:
            this.upgradeV9ToV10(configs);
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private void upgradeV9ToV10(List configs) {
      configs.add(new Config(joiner.join("conf", "spoolingPeriod", new Object[0]), 5));
   }

   private void upgradeV8ToV9(List configs) {
      configs.add(new Config(joiner.join("conf", "pathMatcherMode", new Object[0]), PathMatcherMode.GLOB));
   }

   private void upgradeV7ToV8(List configs) {
      DataFormatUpgradeHelper.upgradeAvroParserWithSchemaRegistrySupport(configs);
   }

   private void upgradeV5ToV6(List configs) {
      configs.add(new Config(joiner.join("conf", "allowLateDirectory", new Object[0]), false));
   }

   private void upgradeV4ToV5(List configs) {
      Iterator var2 = configs.iterator();

      while(var2.hasNext()) {
         Config config = (Config)var2.next();
         switch (config.getName()) {
            case "dataFormat":
            case "spoolDir":
            case "overrunLimit":
            case "batchSize":
            case "poolingTimeoutSecs":
            case "filePattern":
            case "maxSpoolFiles":
            case "initialFileToProcess":
            case "errorArchiveDir":
            case "postProcessing":
            case "archiveDir":
            case "retentionTimeMins":
               this.configsToAdd.add(new Config(joiner.join("conf", config.getName(), new Object[0]), config.getValue()));
               this.configsToRemove.add(config);
               break;
            case "charset":
            case "removeCtrlChars":
            case "filePatternInArchive":
            case "csvFileFormat":
            case "csvHeader":
            case "csvMaxObjectLen":
            case "csvCustomDelimiter":
            case "csvCustomEscape":
            case "csvCustomQuote":
            case "csvRecordType":
            case "jsonContent":
            case "jsonMaxObjectLen":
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
            case "avroSchema":
               this.configsToAdd.add(new Config(joiner.join("conf", "dataFormatConfig", new Object[]{config.getName()}), config.getValue()));
               this.configsToRemove.add(config);
               break;
            case "fileCompression":
               this.configsToAdd.add(new Config(joiner.join("conf", "dataFormatConfig", new Object[]{"compression"}), config.getValue()));
               this.configsToRemove.add(config);
               break;
            case "textMaxObjectLen":
               this.configsToAdd.add(new Config(joiner.join("conf", "dataFormatConfig", new Object[]{"textMaxLineLen"}), config.getValue()));
               this.configsToRemove.add(config);
         }
      }

      this.configsToAdd.add(new Config(joiner.join("conf", "dataFormatConfig", new Object[]{"csvSkipStartLines"}), 0));
      configs.addAll(this.configsToAdd);
      configs.removeAll(this.configsToRemove);
   }

   private void upgradeV3ToV4(List configs) {
      Config compressionConfig = null;
      int compressionConfigIndex = -1;

      for(int i = 0; i < configs.size(); ++i) {
         if ("fileCompression".equals(((Config)configs.get(i)).getName())) {
            switch ((String)((Config)configs.get(i)).getValue()) {
               case "AUTOMATIC":
               case "NONE":
                  compressionConfig = new Config("fileCompression", Compression.NONE.name());
                  break;
               case "ZIP":
                  compressionConfig = new Config("fileCompression", Compression.ARCHIVE.name());
                  break;
               case "GZIP":
                  compressionConfig = new Config("fileCompression", Compression.COMPRESSED_FILE.name());
            }

            compressionConfigIndex = i;
            break;
         }
      }

      if (compressionConfigIndex != -1) {
         configs.remove(compressionConfigIndex);
         configs.add(compressionConfigIndex, compressionConfig);
      }

      configs.add(new Config("filePatternInArchive", "*"));
   }

   private void upgradeV1ToV2(List configs) {
      configs.add(new Config("fileCompression", "AUTOMATIC"));
      configs.add(new Config("csvCustomDelimiter", '|'));
      configs.add(new Config("csvCustomEscape", '\\'));
      configs.add(new Config("csvCustomQuote", '"'));
   }

   private void upgradeV2ToV3(List configs) {
      configs.add(new Config("csvRecordType", "LIST"));
   }

   private void upgradeV6ToV7(List configs) {
      configs.add(new Config(joiner.join("conf", "useLastModified", new Object[0]), FileOrdering.LEXICOGRAPHICAL.name()));
   }
}
