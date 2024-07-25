package com.streamsets.pipeline.stage.origin.restservice;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.upgrade.UpgraderUtils;
import com.streamsets.pipeline.lib.tls.KeyStoreType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RestServicePushSourceUpgrader implements StageUpgrader {
   public List upgrade(List configs, StageUpgrader.Context context) throws StageException {
      switch (context.getFromVersion()) {
         case 1:
            this.upgradeV1ToV2(configs);
         case 2:
            this.upgradeV2ToV3(configs);
         case 3:
            this.upgradeV3ToV4(configs);
         case 4:
            this.upgradeV4ToV5(configs);
            return configs;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{context.getFromVersion()}));
      }
   }

   private void upgradeV1ToV2(List configs) {
      configs.add(new Config("httpConfigs.tlsConfigBean.trustStoreFilePath", ""));
      configs.add(new Config("httpConfigs.tlsConfigBean.trustStoreType", KeyStoreType.JKS));
      configs.add(new Config("httpConfigs.tlsConfigBean.trustStorePassword", ""));
      configs.add(new Config("httpConfigs.tlsConfigBean.trustStoreAlgorithm", "SunX509"));
      configs.add(new Config("httpConfigs.needClientAuth", false));
   }

   private void upgradeV2ToV3(List configs) {
      configs.add(new Config("responseConfig.sendRawResponse", false));
   }

   private void upgradeV3ToV4(List configs) {
      configs.add(new Config("dataFormatConfig.preserveRootElement", false));
   }

   private void upgradeV4ToV5(List configs) {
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
