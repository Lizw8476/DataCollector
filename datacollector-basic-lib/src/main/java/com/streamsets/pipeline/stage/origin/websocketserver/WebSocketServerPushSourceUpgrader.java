package com.streamsets.pipeline.stage.origin.websocketserver;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.stage.util.tls.TlsConfigBeanUpgradeUtil;
import java.util.List;

public class WebSocketServerPushSourceUpgrader implements StageUpgrader {
   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
         case 2:
         case 3:
         case 4:
         case 5:
         case 6:
         case 7:
         case 8:
         case 9:
            TlsConfigBeanUpgradeUtil.upgradeRawKeyStoreConfigsToTlsConfigBean(configs, "webSocketConfigs.", "keyStoreFile", "keyStorePassword", "sslEnabled", "tlsEnabled");
            if (toVersion == 10) {
               break;
            }
         case 10:
            this.upgradeV10ToV11(configs);
         case 11:
            this.upgradeV11ToV12(configs);
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private void upgradeV10ToV11(List configs) {
      configs.add(new Config("responseConfig.dataFormat", DataFormat.JSON.toString()));
      configs.add(new Config("responseConfig.dataGeneratorFormatConfig.charset", "UTF-8"));
      configs.add(new Config("responseConfig.dataGeneratorFormatConfig.jsonMode", "MULTIPLE_OBJECTS"));
   }

   private void upgradeV11ToV12(List configs) {
      configs.add(new Config("responseConfig.sendRawResponse", false));
   }
}
