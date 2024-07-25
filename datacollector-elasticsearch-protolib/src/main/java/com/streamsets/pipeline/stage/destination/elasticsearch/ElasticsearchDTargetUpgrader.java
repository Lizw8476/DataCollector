package com.streamsets.pipeline.stage.destination.elasticsearch;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class ElasticsearchDTargetUpgrader implements StageUpgrader {
   private static final String DEFAULT_HTTP_URI = "hostname";
   static final String OLD_CONFIG_PREFIX = "elasticSearchConfigBean.";
   static final String OLD_SECURITY_PREFIX = "elasticSearchConfigBean.securityConfigBean.";
   static final String CURRENT_CONFIG_PREFIX = "elasticSearchConfig.";
   static final String CURRENT_SECURITY_CONFIG_PREFIX = "securityConfig.";

   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            upgradeV1ToV2(configs);
            if (toVersion == 2) {
               break;
            }
         case 2:
            this.upgradeV2ToV3(configs);
            if (toVersion == 3) {
               break;
            }
         case 3:
            upgradeV3ToV4(configs);
            if (toVersion == 4) {
               break;
            }
         case 4:
            upgradeV4ToV5(configs);
            if (toVersion == 5) {
               break;
            }
         case 5:
            upgradeV5ToV6(configs);
            if (toVersion == 6) {
               break;
            }
         case 6:
            configs = this.upgradeV6ToV7(configs);
            if (toVersion == 7) {
               break;
            }
         case 7:
            this.upgradeV7ToV8(configs);
            if (toVersion == 8) {
               break;
            }
         case 8:
            this.upgradeV8ToV9(configs);
            if (toVersion == 9) {
               break;
            }
         case 9:
            this.upgradeV9toV10(configs);
            if (toVersion == 10) {
            }
         case 10:
         case 11:
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private static void upgradeV1ToV2(List configs) {
      configs.add(new Config("timeDriver", "${time:now()}"));
      configs.add(new Config("timeZoneID", "UTC"));
   }

   private void upgradeV2ToV3(List configs) {
      List configsToRemove = new ArrayList();
      List configsToAdd = new ArrayList();
      Iterator var4 = configs.iterator();

      while(true) {
         while(var4.hasNext()) {
            Config config = (Config)var4.next();
            switch (config.getName()) {
               case "clusterName":
               case "uris":
               case "timeDriver":
               case "timeZoneID":
               case "indexTemplate":
               case "typeTemplate":
               case "docIdTemplate":
               case "charset":
                  configsToAdd.add(new Config("elasticSearchConfigBean." + config.getName(), config.getValue()));
                  configsToRemove.add(config);
                  break;
               case "configs":
                  List keyValues = (List)config.getValue();
                  Map clientSniffKeyValue = null;
                  Iterator var10 = keyValues.iterator();

                  while(var10.hasNext()) {
                     Map keyValue = (Map)var10.next();
                     Iterator var12 = keyValue.entrySet().iterator();

                     while(var12.hasNext()) {
                        Map.Entry entry = (Map.Entry)var12.next();
                        if (entry.getValue().equals("client.transport.sniff")) {
                           clientSniffKeyValue = keyValue;
                        }
                     }
                  }

                  if (clientSniffKeyValue != null) {
                     keyValues.remove(clientSniffKeyValue);
                  }

                  configsToAdd.add(new Config("elasticSearchConfigBean." + config.getName(), keyValues));
                  configsToRemove.add(config);
            }
         }

         configs.addAll(configsToAdd);
         configs.removeAll(configsToRemove);
         return;
      }
   }

   private static void upgradeV3ToV4(List configs) {
      configs.add(new Config("elasticSearchConfigBean.httpUri", "hostname"));
   }

   private static void upgradeV4ToV5(List configs) {
      List configsToRemove = new ArrayList();
      List configsToAdd = new ArrayList();
      Iterator var3 = configs.iterator();

      while(var3.hasNext()) {
         Config config = (Config)var3.next();
         if (config.getName().equals("elasticSearchConfigBean.useFound")) {
            configsToAdd.add(new Config(config.getName().replace("useFound", "useElasticCloud"), config.getValue()));
            configsToRemove.add(config);
            break;
         }
      }

      configs.addAll(configsToAdd);
      configs.removeAll(configsToRemove);
   }

   private static void upgradeV5ToV6(List configs) {
      List configsToRemove = new ArrayList();
      List configsToAdd = new ArrayList();
      Iterator var3 = configs.iterator();

      while(var3.hasNext()) {
         Config config = (Config)var3.next();
         if (config.getName().equals("elasticSearchConfigBean.shieldConfigBean.shieldUser")) {
            configsToAdd.add(new Config(config.getName().replace("shield", "security"), config.getValue()));
            configsToRemove.add(config);
         }

         if (config.getName().equals("elasticSearchConfigBean.shieldConfigBean.shieldTransportSsl")) {
            configsToRemove.add(config);
         }

         if (config.getName().equals("elasticSearchConfigBean.shieldConfigBean.sslKeystorePath")) {
            configsToRemove.add(config);
         }

         if (config.getName().equals("elasticSearchConfigBean.shieldConfigBean.sslKeystorePassword")) {
            configsToRemove.add(config);
         }

         if (config.getName().equals("elasticSearchConfigBean.shieldConfigBean.sslTruststorePath")) {
            configsToAdd.add(new Config(config.getName().replace("shield", "security"), config.getValue()));
            configsToRemove.add(config);
         }

         if (config.getName().equals("elasticSearchConfigBean.shieldConfigBean.sslTruststorePassword")) {
            configsToAdd.add(new Config(config.getName().replace("shield", "security"), config.getValue()));
            configsToRemove.add(config);
         }

         if (config.getName().equals("elasticSearchConfigBean.clusterName")) {
            configsToRemove.add(config);
         }

         if (config.getName().equals("elasticSearchConfigBean.uris")) {
            configsToRemove.add(config);
         }

         if (config.getName().equals("elasticSearchConfigBean.httpUri")) {
            String configValue = (String)Optional.ofNullable((String)config.getValue()).orElse("hostname");
            if (!configValue.isEmpty() && !configValue.equals("hostname")) {
               configsToAdd.add(new Config("elasticSearchConfigBean.httpUris", Arrays.asList(configValue)));
            }

            configsToRemove.add(config);
         }

         if (config.getName().equals("elasticSearchConfigBean.useShield")) {
            configsToAdd.add(new Config(config.getName().replace("Shield", "Security"), config.getValue()));
            configsToRemove.add(config);
         }

         if (config.getName().equals("elasticSearchConfigBean.useElasticCloud")) {
            configsToRemove.add(config);
         }

         if (config.getName().equals("elasticSearchConfigBean.configs")) {
            configsToAdd.add(new Config(config.getName().replace("configs", "params"), config.getValue()));
            configsToRemove.add(config);
         }

         if (config.getName().equals("elasticSearchConfigBean.upsert")) {
            if ((Boolean)config.getValue()) {
               configsToAdd.add(new Config("elasticSearchConfigBean.defaultOperation", "INDEX"));
            } else {
               configsToAdd.add(new Config("elasticSearchConfigBean.defaultOperation", "CREATE"));
            }

            configsToRemove.add(config);
         }
      }

      configs.addAll(configsToAdd);
      configs.removeAll(configsToRemove);
   }

   private List upgradeV6ToV7(List configs) {
      return (List)configs.stream().map((config) -> {
         if (config.getName().startsWith("elasticSearchConfigBean.securityConfigBean.")) {
            return new Config(config.getName().replace("elasticSearchConfigBean.securityConfigBean.", "elasticSearchConfig.securityConfig."), config.getValue());
         } else {
            return config.getName().startsWith("elasticSearchConfigBean.") ? new Config(config.getName().replace("elasticSearchConfigBean.", "elasticSearchConfig."), config.getValue()) : config;
         }
      }).map((config) -> {
         return config.getName().contains("sslTruststore") ? new Config(config.getName().replace("sslTruststore", "sslTrustStore"), config.getValue()) : config;
      }).collect(Collectors.toList());
   }

   private void upgradeV7ToV8(List configs) {
      configs.add(new Config("elasticSearchConfig.parentIdTemplate", ""));
      configs.add(new Config("elasticSearchConfig.routingTemplate", ""));
   }

   private void upgradeV8ToV9(List configs) {
      configs.add(new Config("elasticSearchConfig.securityConfig.securityMode", "BASIC"));
      configs.add(new Config("elasticSearchConfig.securityConfig.awsRegion", "US_EAST_2"));
   }

   private void upgradeV9toV10(List configs) {
      configs.add(new Config("elasticSearchConfig.rawAdditionalProperties", "{\n}"));
   }
}
