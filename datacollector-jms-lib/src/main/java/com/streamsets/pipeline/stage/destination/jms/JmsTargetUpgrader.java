package com.streamsets.pipeline.stage.destination.jms;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.service.dataformats.DataFormatGeneratorService;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;

public class JmsTargetUpgrader implements StageUpgrader {
   public List upgrade(List configs, StageUpgrader.Context context) throws StageException {
      switch (context.getFromVersion()) {
         case 1:
            this.upgradeV1ToV2(configs, context);
            if (context.getToVersion() == 2) {
               break;
            }
         case 2:
            this.upgradeV2toV3(configs, context);
            if (context.getToVersion() != 3) {
               throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{context.getFromVersion()}));
            }
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{context.getFromVersion()}));
      }

      return configs;
   }

   private void upgradeV1ToV2(List configs, StageUpgrader.Context context) {
      List dataFormatConfigs = (List)configs.stream().filter((c) -> {
         return c.getName().startsWith("dataFormat");
      }).collect(Collectors.toList());
      configs.removeAll(dataFormatConfigs);
      dataFormatConfigs = (List)dataFormatConfigs.stream().map((c) -> {
         return new Config(c.getName().replace("dataFormatConfig.", "dataGeneratorFormatConfig."), c.getValue());
      }).collect(Collectors.toList());
      context.registerService(DataFormatGeneratorService.class, dataFormatConfigs);
   }

   private void upgradeV2toV3(List configs, StageUpgrader.Context context) {
      List configsToRemove = new ArrayList();
      List configsToAdd = new ArrayList();
      Iterator var5 = configs.iterator();

      while(var5.hasNext()) {
         Config config = (Config)var5.next();
         switch (config.getName()) {
            case "jmsTargetConfig.initialContextFactory":
               configsToRemove.add(config);
               configsToAdd.add(new Config("jmsTargetConfig.connection.initialContextFactory", config.getValue()));
               break;
            case "jmsTargetConfig.connectionFactory":
               configsToRemove.add(config);
               configsToAdd.add(new Config("jmsTargetConfig.connection.connectionFactory", config.getValue()));
               break;
            case "jmsTargetConfig.providerURL":
               configsToRemove.add(config);
               configsToAdd.add(new Config("jmsTargetConfig.connection.providerURL", config.getValue()));
               break;
            case "credentialsConfig.useCredentials":
               configsToRemove.add(config);
               configsToAdd.add(new Config("jmsTargetConfig.connection.useCredentials", config.getValue()));
               break;
            case "credentialsConfig.username":
               configsToRemove.add(config);
               configsToAdd.add(new Config("jmsTargetConfig.connection.username", config.getValue()));
               break;
            case "credentialsConfig.password":
               configsToRemove.add(config);
               configsToAdd.add(new Config("jmsTargetConfig.connection.password", config.getValue()));
         }
      }

      configs.add(new Config("jmsTargetConfig.connection.additionalSecurityProps", null));
      configs.removeAll(configsToRemove);
      configs.addAll(configsToAdd);
   }
}
