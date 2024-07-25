package com.streamsets.pipeline.stage.origin.multikafka;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.kafka.KafkaAutoOffsetReset;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class MultiKafkaSourceUpgrader implements StageUpgrader {
   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            this.upgradeV1ToV2(configs);
            if (toVersion == 2) {
               break;
            }
         case 2:
         case 3:
            if (toVersion != 3 && toVersion != 4) {
               throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
            }
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private void upgradeV1ToV2(List configs) {
      String autoOffsetReset = "null";
      Iterator var3 = configs.iterator();

      while(var3.hasNext()) {
         Config config = (Config)var3.next();
         if ("kafkaOptions".equals(config.getName())) {
            Map kafkaOptions = (Map)config.getValue();
            autoOffsetReset = (String)kafkaOptions.remove("auto.offset.reset");
         }
      }

      switch (autoOffsetReset) {
         case "earliest":
            configs.add(new Config("conf.kafkaAutoOffsetReset", KafkaAutoOffsetReset.EARLIEST));
            break;
         case "latest":
            configs.add(new Config("conf.kafkaAutoOffsetReset", KafkaAutoOffsetReset.LATEST));
            break;
         case "none":
            configs.add(new Config("conf.kafkaAutoOffsetReset", KafkaAutoOffsetReset.NONE));
            break;
         default:
            configs.add(new Config("conf.kafkaAutoOffsetReset", KafkaAutoOffsetReset.EARLIEST));
      }

      configs.add(new Config("conf.timestampToSearchOffsets", 0));
   }
}
