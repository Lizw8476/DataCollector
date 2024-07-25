package com.streamsets.pipeline.stage.origin.jms;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.service.dataformats.DataFormatParserService;
import com.streamsets.pipeline.config.upgrade.DataFormatUpgradeHelper;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;

public class JmsSourceUpgrader implements StageUpgrader {
   public List upgrade(List configs, StageUpgrader.Context context) throws StageException {
      switch (context.getFromVersion()) {
         case 1:
            upgradeV1ToV2(configs);
            if (context.getToVersion() == 2) {
               break;
            }
         case 2:
            upgradeV2ToV3(configs);
            if (context.getToVersion() == 3) {
               break;
            }
         case 3:
            upgradeV3ToV4(configs);
            if (context.getToVersion() == 4) {
               break;
            }
         case 4:
            if (context.getToVersion() == 5) {
               break;
            }

            upgradeV4ToV5(configs);
         case 5:
            upgradeV5ToV6(configs, context);
            if (context.getToVersion() == 6) {
               break;
            }
         case 6:
            upgradeV6ToV7(configs);
            if (context.getToVersion() == 7) {
               break;
            }
         case 7:
            this.upgradeV7toV8(configs, context);
            if (context.getToVersion() != 8) {
               throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{context.getFromVersion()}));
            }
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{context.getFromVersion()}));
      }

      return configs;
   }

   private static void upgradeV4ToV5(List configs) {
      DataFormatUpgradeHelper.upgradeAvroParserWithSchemaRegistrySupport(configs);
   }

   private static void upgradeV1ToV2(List configs) {
      configs.add(new Config("dataFormatConfig.compression", "NONE"));
      configs.add(new Config("dataFormatConfig.useCustomDelimiter", false));
      configs.add(new Config("dataFormatConfig.filePatternInArchive", "*"));
   }

   private static void upgradeV2ToV3(List configs) {
      configs.add(new Config("jmsConfig.destinationType", "UNKNOWN"));
      configs.add(new Config("dataFormatConfig.csvSkipStartLines", 0));
   }

   private static void upgradeV3ToV4(List configs) {
      configs.add(new Config("jmsConfig.contextProperties", new ArrayList()));
   }

   private static void upgradeV5ToV6(List configs, StageUpgrader.Context context) {
      List dataFormatConfigs = (List)configs.stream().filter((c) -> {
         return c.getName().startsWith("dataFormat");
      }).collect(Collectors.toList());
      configs.removeAll(dataFormatConfigs);
      if (dataFormatConfigs.stream().noneMatch((c) -> {
         return "dataFormatConfig.compression".equals(c.getName());
      })) {
         dataFormatConfigs.add(new Config("dataFormatConfig.compression", "NONE"));
      }

      context.registerService(DataFormatParserService.class, dataFormatConfigs);
   }

   private static void upgradeV6ToV7(List configs) {
      configs.add(new Config("jmsConfig.useClientID", false));
      configs.add(new Config("jmsConfig.clientID", null));
      configs.add(new Config("jmsConfig.durableSubscription", false));
      configs.add(new Config("jmsConfig.durableSubscriptionName", null));
   }

   private void upgradeV7toV8(List configs, StageUpgrader.Context context) {
      List configsToRemove = new ArrayList();
      List configsToAdd = new ArrayList();
      Iterator var5 = configs.iterator();

      while(var5.hasNext()) {
         Config config = (Config)var5.next();
         switch (config.getName()) {
            case "jmsConfig.initialContextFactory":
               configsToRemove.add(config);
               configsToAdd.add(new Config("jmsConfig.connection.initialContextFactory", config.getValue()));
               break;
            case "jmsConfig.connectionFactory":
               configsToRemove.add(config);
               configsToAdd.add(new Config("jmsConfig.connection.connectionFactory", config.getValue()));
               break;
            case "jmsConfig.providerURL":
               configsToRemove.add(config);
               configsToAdd.add(new Config("jmsConfig.connection.providerURL", config.getValue()));
               break;
            case "credentialsConfig.useCredentials":
               configsToRemove.add(config);
               configsToAdd.add(new Config("jmsConfig.connection.useCredentials", config.getValue()));
               break;
            case "credentialsConfig.username":
               configsToRemove.add(config);
               configsToAdd.add(new Config("jmsConfig.connection.username", config.getValue()));
               break;
            case "credentialsConfig.password":
               configsToRemove.add(config);
               configsToAdd.add(new Config("jmsConfig.connection.password", config.getValue()));
         }
      }

      configs.add(new Config("jmsConfig.connection.additionalSecurityProps", null));
      configs.removeAll(configsToRemove);
      configs.addAll(configsToAdd);
   }
}
