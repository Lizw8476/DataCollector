package com.streamsets.pipeline.stage.processor.aggregation;

import com.google.common.base.Joiner;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.List;

public class AggregationProcessorUpgrader implements StageUpgrader {
   static final Joiner JOINER = Joiner.on(".");
   static final String CONFIG = "config";
   static final String EVENT_RECORD_TEXT_FIELD = "eventRecordWithTextField";

   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            this.upgradeV1ToV2(configs);
            return configs;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }
   }

   private void upgradeV1ToV2(List configs) {
      configs.add(new Config(JOINER.join("config", "eventRecordWithTextField", new Object[0]), true));
   }
}
