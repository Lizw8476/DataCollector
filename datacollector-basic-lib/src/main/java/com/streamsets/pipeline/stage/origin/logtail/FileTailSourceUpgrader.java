package com.streamsets.pipeline.stage.origin.logtail;

import com.google.common.base.Joiner;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.upgrade.DataFormatUpgradeHelper;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class FileTailSourceUpgrader implements StageUpgrader {
   private static final String CONF = "conf";
   private static final String DATA_FORMAT_CONFIG = "dataFormatConfig";
   private static final String ALLOW_LATE_DIRECTORIES = "allowLateDirectories";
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
            upgradeV3ToV4(configs);
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private static void upgradeV3ToV4(List configs) {
      DataFormatUpgradeHelper.ensureAvroSchemaExists(configs, joiner.join("conf", "dataFormatConfig", new Object[0]));
      DataFormatUpgradeHelper.upgradeAvroParserWithSchemaRegistrySupport(configs);
   }

   private void upgradeV1ToV2(List configs) {
      Iterator var2 = configs.iterator();

      while(var2.hasNext()) {
         Config config = (Config)var2.next();
         switch (config.getName()) {
            case "dataFormat":
            case "multiLineMainPattern":
            case "batchSize":
            case "maxWaitTimeSecs":
            case "fileInfos":
            case "postProcessing":
            case "archiveDir":
               this.configsToAdd.add(new Config(joiner.join("conf", config.getName(), new Object[0]), config.getValue()));
               this.configsToRemove.add(config);
               break;
            case "charset":
            case "removeCtrlChars":
            case "logMode":
            case "logMaxObjectLen":
            case "retainOriginalLine":
            case "customLogFormat":
            case "regex":
            case "fieldPathsToGroupName":
            case "grokPatternDefinition":
            case "grokPattern":
            case "enableLog4jCustomLogFormat":
            case "log4jCustomLogFormat":
               this.configsToAdd.add(new Config(joiner.join("conf", "dataFormatConfig", new Object[]{config.getName()}), config.getValue()));
               this.configsToRemove.add(config);
               break;
            case "maxLineLength":
               this.configsToAdd.add(new Config(joiner.join("conf", "dataFormatConfig", new Object[]{"textMaxLineLen"}), config.getValue()));
               this.configsToAdd.add(new Config(joiner.join("conf", "dataFormatConfig", new Object[]{"jsonMaxObjectLen"}), config.getValue()));
               this.configsToAdd.add(new Config(joiner.join("conf", "dataFormatConfig", new Object[]{"logMaxObjectLen"}), config.getValue()));
               this.configsToRemove.add(config);
         }
      }

      configs.addAll(this.configsToAdd);
      configs.removeAll(this.configsToRemove);
   }

   private void upgradeV2ToV3(List configs) {
      configs.add(new Config(joiner.join("conf", "allowLateDirectories", new Object[0]), false));
   }
}
