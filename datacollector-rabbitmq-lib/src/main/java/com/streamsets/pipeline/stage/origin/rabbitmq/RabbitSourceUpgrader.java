package com.streamsets.pipeline.stage.origin.rabbitmq;

import com.google.common.base.Joiner;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.upgrade.DataFormatUpgradeHelper;
import java.util.List;

public class RabbitSourceUpgrader implements StageUpgrader {
   private static final Joiner JOINER = Joiner.on(".");
   private static final String CONF = "conf";
   private static final String PRODUCE_ONE_RECORD_PER_MESSAGE = "produceSingleRecordPerMessage";

   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            upgradeV1ToV2(configs);
            if (toVersion == 2) {
               break;
            }
         case 2:
            upgradeV2ToV3(configs);
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private static void upgradeV2ToV3(List configs) {
      DataFormatUpgradeHelper.upgradeAvroParserWithSchemaRegistrySupport(configs);
   }

   private static void upgradeV1ToV2(List configs) {
      configs.add(new Config(JOINER.join("conf", "produceSingleRecordPerMessage", new Object[0]), false));
   }
}
