package com.streamsets.pipeline.stage.lib.kinesis;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.stage.lib.aws.AWSCredentialMode;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public abstract class KinesisBaseUpgrader implements StageUpgrader {
   private final List configsToRemove = new ArrayList();
   private final List configsToAdd = new ArrayList();

   protected void moveConfigToBean(Config config, String beanName) {
      this.configsToRemove.add(config);
      this.configsToAdd.add(new Config(beanName + "." + config.getName(), config.getValue()));
   }

   protected void commitMove(List configs) {
      configs.removeAll(this.configsToRemove);
      configs.addAll(this.configsToAdd);
      this.configsToRemove.clear();
      this.configsToAdd.clear();
   }

   protected void upgradeToCommonConfigBeanV1(List configs, String beanName) {
      Iterator var3 = configs.iterator();

      while(var3.hasNext()) {
         Config config = (Config)var3.next();
         switch (config.getName()) {
            case "region":
            case "streamName":
            case "dataFormat":
            case "awsAccessKeyId":
            case "awsSecretAccessKey":
               this.moveConfigToBean(config, beanName);
         }
      }

      this.commitMove(configs);
   }

   protected void updateCredentialMode(List configs) {
      AWSCredentialMode credentialMode = AWSCredentialMode.WITH_IAM_ROLES;
      Config awsAccessKeyIdConfig = (Config)configs.stream().filter((config) -> {
         return config.getName().equals("kinesisConfig.awsConfig.awsAccessKeyId");
      }).findFirst().orElse(null);
      Config awsSecretAccessKeyConfig = (Config)configs.stream().filter((config) -> {
         return config.getName().equals("kinesisConfig.awsConfig.awsSecretAccessKey");
      }).findFirst().orElse(null);
      if (awsAccessKeyIdConfig != null && awsAccessKeyIdConfig.getValue() != null && awsSecretAccessKeyConfig != null && awsSecretAccessKeyConfig.getValue() != null) {
         credentialMode = AWSCredentialMode.WITH_CREDENTIALS;
      }

      configs.add(new Config("kinesisConfig.awsConfig.credentialMode", credentialMode));
   }
}
