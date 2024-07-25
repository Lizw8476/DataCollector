package com.streamsets.pipeline.stage.processor.fieldtypeconverter;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.ZonedDateTimeFormat;
import java.util.List;
import java.util.Map;

public class FieldTypeConverterProcessorUpgrader implements StageUpgrader {
   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            this.upgradeV1ToV2(configs);
            return configs;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }
   }

   private void upgradeV1ToV2(List<Config> configs) {
      configs.stream().filter((config) -> {
         return config.getName().equals("fieldTypeConverterConfigs") || config.getName().equals("wholeTypeConverterConfigs");
      }).forEach((config) -> {
         List<Map<String, Object>> configList = (List)config.getValue();
         configList.forEach((configMap) -> {
            configMap.put("zonedDateTimeFormat", ZonedDateTimeFormat.ISO_ZONED_DATE_TIME);
            configMap.put("otherZonedDateTimeFormat", "");
         });
      });
   }
}
