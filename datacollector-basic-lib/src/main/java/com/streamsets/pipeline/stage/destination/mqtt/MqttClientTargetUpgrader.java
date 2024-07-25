package com.streamsets.pipeline.stage.destination.mqtt;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.origin.mqtt.MqttClientSourceUpgrader;
import com.streamsets.pipeline.stage.util.tls.TlsConfigBeanUpgradeUtil;
import java.util.List;

public class MqttClientTargetUpgrader implements StageUpgrader {
   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            TlsConfigBeanUpgradeUtil.upgradeHttpSslConfigBeanToTlsConfigBean(configs, "commonConf.");
            if (toVersion == 2) {
               break;
            }
         case 2:
            MqttClientSourceUpgrader.addCleanSessionFlag(configs);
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

   private void upgradeV3ToV4(List configs) {
      configs.add(new Config("publisherConf.runtimeTopicResolution", false));
      configs.add(new Config("publisherConf.topicExpression", "${record:value('/topic')}"));
      configs.add(new Config("publisherConf.topicWhiteList", "*"));
   }
}
