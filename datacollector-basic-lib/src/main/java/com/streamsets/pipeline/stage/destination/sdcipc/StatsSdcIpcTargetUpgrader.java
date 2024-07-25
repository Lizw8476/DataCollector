package com.streamsets.pipeline.stage.destination.sdcipc;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.util.tls.TlsConfigBeanUpgradeUtil;
import java.util.List;

public class StatsSdcIpcTargetUpgrader implements StageUpgrader {
   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            TlsConfigBeanUpgradeUtil.upgradeRawTrustStoreConfigsToTlsConfigBean(configs, "config.", "trustStoreFile", "trustStorePassword", "sslEnabled", "tlsEnabled");
            return configs;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }
   }
}
