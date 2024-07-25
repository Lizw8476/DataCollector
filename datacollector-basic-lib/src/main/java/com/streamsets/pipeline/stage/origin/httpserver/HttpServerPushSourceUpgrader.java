package com.streamsets.pipeline.stage.origin.httpserver;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.upgrade.UpgraderUtils;
import com.streamsets.pipeline.stage.util.tls.TlsConfigBeanUpgradeUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HttpServerPushSourceUpgrader implements StageUpgrader {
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
            TlsConfigBeanUpgradeUtil.upgradeRawKeyStoreConfigsToTlsConfigBean(configs, "httpConfigs.", "keyStoreFile", "keyStorePassword", "sslEnabled", "tlsEnabled");
            if (toVersion == 10) {
               break;
            }
         case 10:
            this.upgradeFromV10toV11(configs);
            if (toVersion == 11) {
            }
         case 11:
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private void upgradeFromV10toV11(List configs) {
      Config appIdConfig = UpgraderUtils.getAndRemoveConfigWithName(configs, "httpConfigs.appId");
      if (appIdConfig != null) {
         List credentialValueBeanList = new ArrayList();
         Map mapCredentialValueBean = new HashMap();
         mapCredentialValueBean.put("appId", appIdConfig.getValue());
         credentialValueBeanList.add(mapCredentialValueBean);
         configs.add(new Config("httpConfigs.appIds", credentialValueBeanList));
      }

   }
}
