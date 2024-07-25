package com.streamsets.pipeline.stage.destination.http;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.http.logging.HttpConfigUpgraderUtil;
import com.streamsets.pipeline.stage.destination.lib.ResponseType;
import com.streamsets.pipeline.stage.util.tls.TlsConfigBeanUpgradeUtil;
import java.util.List;

public class HttpClientTargetUpgrader implements StageUpgrader {
   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            TlsConfigBeanUpgradeUtil.upgradeHttpSslConfigBeanToTlsConfigBean(configs, "conf.client.");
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
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private void upgradeV2ToV3(List configs) {
      HttpConfigUpgraderUtil.addDefaultRequestLoggingConfigs(configs, "conf.client");
   }

   private void upgradeV3ToV4(List configs) {
      configs.add(new Config("conf.responseConf.sendResponseToOrigin", false));
      configs.add(new Config("conf.responseConf.responseType", ResponseType.SUCCESS_RECORDS));
   }
}
