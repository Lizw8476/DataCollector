package com.streamsets.pipeline.stage.processor.hive;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.List;

public class HiveMetadataProcessorUpgrader implements StageUpgrader {
   private static final String DATA_FORMAT = "dataFormat";
   private static final String DATA_FORMAT_AVRO;
   private static final String COMMENT_EXPRESSION = "commentExpression";
   private static final String CONVERT_TIMES_TO_STRING = "convertTimesToString";

   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            this.upgradeV1ToV2(configs);
            if (toVersion == 2) {
               break;
            }
         case 2:
            this.upgradeV2ToV3(configs);
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private void upgradeV1ToV2(List configs) {
      List configsToAdd = new ArrayList();
      configsToAdd.add(new Config("dataFormat", DATA_FORMAT_AVRO));
      configsToAdd.add(new Config("commentExpression", ""));
      configs.addAll(configsToAdd);
   }

   private void upgradeV2ToV3(List configs) {
      configs.add(new Config("convertTimesToString", true));
   }

   static {
      DATA_FORMAT_AVRO = HMPDataFormat.AVRO.name();
   }
}
