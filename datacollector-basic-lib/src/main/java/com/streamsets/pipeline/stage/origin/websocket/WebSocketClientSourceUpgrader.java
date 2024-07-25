package com.streamsets.pipeline.stage.origin.websocket;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.DataFormat;
import java.util.List;

public class WebSocketClientSourceUpgrader implements StageUpgrader {
   public List upgrade(List configs, StageUpgrader.Context context) throws StageException {
      switch (context.getFromVersion()) {
         case 1:
            this.upgradeV1ToV2(configs);
            if (context.getToVersion() == 2) {
               break;
            }
         case 2:
            this.upgradeV2ToV3(configs);
            if (context.getToVersion() == 3) {
               break;
            }
         case 3:
            this.upgradeV3ToV4(configs);
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{context.getFromVersion()}));
      }

      return configs;
   }

   private void upgradeV1ToV2(List configs) {
      configs.add(new Config("conf.requestBody", ""));
   }

   private void upgradeV2ToV3(List configs) {
      configs.add(new Config("responseConfig.dataFormat", DataFormat.JSON.toString()));
      configs.add(new Config("responseConfig.dataGeneratorFormatConfig.charset", "UTF-8"));
      configs.add(new Config("responseConfig.dataGeneratorFormatConfig.jsonMode", "MULTIPLE_OBJECTS"));
   }

   private void upgradeV3ToV4(List configs) {
      configs.add(new Config("responseConfig.sendRawResponse", false));
   }
}
