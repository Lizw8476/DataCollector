package com.streamsets.pipeline.stage.origin.http;

import com.google.common.base.Joiner;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.upgrade.DataFormatUpgradeHelper;
import com.streamsets.pipeline.lib.http.AuthenticationType;
import com.streamsets.pipeline.lib.http.JerseyClientUtil;
import com.streamsets.pipeline.lib.http.logging.HttpConfigUpgraderUtil;
import com.streamsets.pipeline.stage.util.tls.TlsConfigBeanUpgradeUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class HttpClientSourceUpgrader implements StageUpgrader {
   private static final String CONF = "conf";
   private static final String CLIENT = "client";
   private static final String BASIC = "basic";
   private static final String AUTH_TYPE = "authType";
   private static final String OAUTH = "oauth";
   private static final String DATA_FORMAT_CONFIG = "dataFormatConfig";
   private static final String PAGINATION_CONFIG = "pagination";
   private static final Joiner joiner = Joiner.on(".");
   private final List configsToRemove = new ArrayList();
   private final List configsToAdd = new ArrayList();

   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            this.upgradeV1ToV2(configs);
            if (toVersion == 2) {
               break;
            }
         case 2:
            upgradeV2ToV3(configs);
            if (toVersion == 3) {
               break;
            }
         case 3:
            this.upgradeV3ToV4(configs);
            if (toVersion == 4) {
               break;
            }
         case 4:
            upgradeV4ToV5(configs);
            if (toVersion == 5) {
               break;
            }
         case 5:
            this.upgradeV5ToV6(configs);
            if (toVersion == 6) {
               break;
            }
         case 6:
            JerseyClientUtil.upgradeToJerseyConfigBean(configs);
            if (toVersion == 7) {
               break;
            }
         case 7:
            this.upgradeV7ToV8(configs);
            if (toVersion == 8) {
               break;
            }
         case 8:
            upgradeV8ToV9(configs);
            if (toVersion == 9) {
               break;
            }
         case 9:
            upgradeV9ToV10(configs);
            if (toVersion == 10) {
               break;
            }
         case 10:
            upgradeV10ToV11(configs);
            if (toVersion == 11) {
               break;
            }
         case 11:
            this.upgradeV11ToV12(configs);
            if (toVersion == 12) {
               break;
            }
         case 12:
            this.upgradeV12ToV13(configs);
            if (toVersion == 13) {
               break;
            }
         case 13:
            this.upgradeV13ToV14(configs);
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private void upgradeV11ToV12(List configs) {
      configs.add(new Config(joiner.join("conf", "pagination", new Object[]{"keepAllFields"}), false));
   }

   private void upgradeV12ToV13(List configs) {
      TlsConfigBeanUpgradeUtil.upgradeHttpSslConfigBeanToTlsConfigBean(configs, "conf.client.");
   }

   private void upgradeV13ToV14(List configs) {
      HttpConfigUpgraderUtil.addDefaultRequestLoggingConfigs(configs, "conf.client");
   }

   private static void upgradeV8ToV9(List configs) {
      DataFormatUpgradeHelper.ensureAvroSchemaExists(configs, joiner.join("conf", "dataFormatConfig", new Object[0]));
      DataFormatUpgradeHelper.upgradeAvroParserWithSchemaRegistrySupport(configs);
   }

   private static void upgradeV9ToV10(List configs) {
      ArrayList statusActions = new ArrayList();
      Map defaultStatusAction = new HashMap();
      defaultStatusAction.put("statusCode", 500);
      defaultStatusAction.put("action", HttpStatusOriginResponseActionConfigBean.DEFAULT_ACTION);
      defaultStatusAction.put("backoffInterval", 1000L);
      defaultStatusAction.put("maxNumRetries", 10);
      statusActions.add(defaultStatusAction);
      configs.add(new Config("conf.responseStatusActionConfigs", statusActions));
      configs.add(new Config(joiner.join("conf", "responseTimeoutActionConfig", new Object[]{"action"}), HttpTimeoutOriginResponseActionConfigBean.DEFAULT_ACTION));
      configs.add(new Config(joiner.join("conf", "responseTimeoutActionConfig", new Object[]{"backoffInterval"}), 1000L));
      configs.add(new Config(joiner.join("conf", "responseTimeoutActionConfig", new Object[]{"maxNumRetries"}), 10));
   }

   private void upgradeV1ToV2(List configs) {
      this.configsToRemove.clear();
      this.configsToAdd.clear();
      Iterator var2 = configs.iterator();

      while(var2.hasNext()) {
         Config config = (Config)var2.next();
         switch (config.getName()) {
            case "dataFormat":
            case "resourceUrl":
            case "httpMethod":
            case "requestData":
            case "requestTimeoutMillis":
            case "httpMode":
            case "pollingInterval":
            case "entityDelimiter":
               this.configsToAdd.add(new Config(joiner.join("conf", config.getName(), new Object[0]), config.getValue()));
               this.configsToRemove.add(config);
               break;
            case "isOAuthEnabled":
               AuthenticationType authType = AuthenticationType.NONE;
               if ((Boolean)config.getValue()) {
                  authType = AuthenticationType.OAUTH;
               }

               this.configsToAdd.add(new Config(joiner.join("conf", "authType", new Object[0]), authType));
               this.configsToRemove.add(config);
               break;
            case "jsonMode":
               this.configsToAdd.add(new Config(joiner.join("conf", "dataFormatConfig", new Object[]{"jsonContent"}), config.getValue()));
               this.configsToRemove.add(config);
               break;
            case "consumerKey":
            case "consumerSecret":
            case "token":
            case "tokenSecret":
               this.configsToAdd.add(new Config(joiner.join("conf", "oauth", new Object[]{config.getName()}), config.getValue()));
               this.configsToRemove.add(config);
               break;
            case "batchSize":
               this.configsToAdd.add(new Config(joiner.join("conf", "basic", new Object[]{"maxBatchSize"}), config.getValue()));
               this.configsToRemove.add(config);
               break;
            case "maxBatchWaitTime":
               this.configsToAdd.add(new Config(joiner.join("conf", "basic", new Object[]{"maxWaitTime"}), config.getValue()));
               this.configsToRemove.add(config);
         }
      }

      this.configsToAdd.add(new Config(joiner.join("conf", "dataFormatConfig", new Object[]{"csvSkipStartLines"}), 0));
      configs.addAll(this.configsToAdd);
      configs.removeAll(this.configsToRemove);
   }

   private static void upgradeV2ToV3(List configs) {
      configs.add(new Config("conf.useProxy", false));
      configs.add(new Config("conf.proxy.uri", ""));
      configs.add(new Config("conf.proxy.username", ""));
      configs.add(new Config("conf.proxy.password", ""));
   }

   private void upgradeV3ToV4(List configs) {
      this.configsToRemove.clear();
      this.configsToAdd.clear();
      Iterator var2 = configs.iterator();

      while(var2.hasNext()) {
         Config config = (Config)var2.next();
         if (joiner.join("conf", "authType", new Object[0]).equals(config.getName()) && AuthenticationType.BASIC.name() == config.getValue()) {
            this.configsToRemove.add(config);
            this.configsToAdd.add(new Config(joiner.join("conf", "authType", new Object[0]), AuthenticationType.UNIVERSAL));
         }
      }

      configs.removeAll(this.configsToRemove);
      configs.addAll(this.configsToAdd);
   }

   private static void upgradeV4ToV5(List configs) {
      configs.add(new Config("conf.headers", new ArrayList()));
   }

   private void upgradeV5ToV6(List configs) {
      this.configsToRemove.clear();
      this.configsToAdd.clear();
      Iterator var2 = configs.iterator();

      while(var2.hasNext()) {
         Config config = (Config)var2.next();
         if (joiner.join("conf", "requestData", new Object[0]).equals(config.getName())) {
            this.configsToRemove.add(config);
            this.configsToAdd.add(new Config(joiner.join("conf", "requestBody", new Object[0]), config.getValue()));
         }
      }

      configs.removeAll(this.configsToRemove);
      configs.addAll(this.configsToAdd);
   }

   private void upgradeV7ToV8(List configs) {
      this.configsToRemove.clear();
      this.configsToAdd.clear();
      Iterator var2 = configs.iterator();

      while(var2.hasNext()) {
         Config config = (Config)var2.next();
         if (joiner.join("conf", "entityDelimiter", new Object[0]).equals(config.getName())) {
            this.configsToRemove.add(config);
         }

         if (joiner.join("conf", "client", new Object[]{"requestTimeoutMillis"}).equals(config.getName())) {
            this.configsToRemove.add(config);
            this.configsToAdd.add(new Config(joiner.join("conf", "client", new Object[]{"readTimeoutMillis"}), config.getValue()));
         }
      }

      this.configsToAdd.add(new Config(joiner.join("conf", "client", new Object[]{"connectTimeoutMillis"}), 0));
      this.configsToAdd.add(new Config(joiner.join("conf", "pagination", new Object[]{"mode"}), PaginationMode.NONE));
      this.configsToAdd.add(new Config(joiner.join("conf", "pagination", new Object[]{"startAt"}), 0));
      this.configsToAdd.add(new Config(joiner.join("conf", "pagination", new Object[]{"resultFieldPath"}), ""));
      this.configsToAdd.add(new Config(joiner.join("conf", "pagination", new Object[]{"rateLimit"}), 2000));
      configs.removeAll(this.configsToRemove);
      configs.addAll(this.configsToAdd);
   }

   private static void upgradeV10ToV11(List configs) {
      configs.add(new Config(joiner.join("conf", "client", new Object[]{"useOAuth2"}), false));
   }
}
