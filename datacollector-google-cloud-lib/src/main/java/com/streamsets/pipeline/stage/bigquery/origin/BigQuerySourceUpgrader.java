package com.streamsets.pipeline.stage.bigquery.origin;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.stage.common.CredentialsProviderType;
import java.util.List;

public class BigQuerySourceUpgrader implements StageUpgrader {
   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List<Config> configs) {
      List newConfigs;
      switch (fromVersion) {
         case 1:
            newConfigs = upgradeV1(configs);
            break;
         default:
            newConfigs = configs;
      }

      return newConfigs;
   }

   private static List upgradeV1(List<Config> configs) {
      configs.add(new Config("conf.credentials.credentialsProvider", CredentialsProviderType.JSON_PROVIDER));
      return configs;
   }
}
