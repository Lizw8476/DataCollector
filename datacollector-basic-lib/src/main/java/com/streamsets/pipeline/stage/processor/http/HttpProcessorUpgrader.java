package com.streamsets.pipeline.stage.processor.http;

import com.google.common.base.Joiner;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.upgrade.DataFormatUpgradeHelper;
import com.streamsets.pipeline.lib.http.HttpCompressionType;
import com.streamsets.pipeline.lib.http.JerseyClientUtil;
import com.streamsets.pipeline.lib.http.logging.HttpConfigUpgraderUtil;
import com.streamsets.pipeline.stage.common.MultipleValuesBehavior;
import com.streamsets.pipeline.stage.util.tls.TlsConfigBeanUpgradeUtil;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class HttpProcessorUpgrader implements StageUpgrader {
   private static final String CONF = "conf";
   private static final String CLIENT = "client";
   private final List configsToRemove = new ArrayList();
   private final List configsToAdd = new ArrayList();
   private static final Joiner joiner = Joiner.on(".");

   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            JerseyClientUtil.upgradeToJerseyConfigBean(configs);
            if (toVersion == 2) {
               break;
            }
         case 2:
            this.upgradeV2ToV3(configs);
            if (toVersion == 3) {
               break;
            }
         case 3:
            this.upgradeV3ToV4(configs);
            if (toVersion == 4) {
               break;
            }
         case 4:
            this.upgradeV4ToV5(configs);
            if (toVersion == 5) {
               break;
            }
         case 5:
            upgradeV5ToV6(configs);
            if (toVersion == 6) {
               break;
            }
         case 6:
            this.upgradeV6ToV7(configs);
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
            this.upgradeV9ToV10(configs);
            if (toVersion == 10) {
               break;
            }
         case 10:
            this.upgradeV10ToV11(configs);
            if (toVersion == 11) {
               break;
            }
         case 11:
            this.upgradeV11ToV12(configs);
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }

      return configs;
   }

   private void upgradeV2ToV3(List configs) {
      configs.add(new Config(joiner.join("conf", "headerOutputLocation", new Object[0]), "HEADER"));
      configs.add(new Config(joiner.join("conf", "headerAttributePrefix", new Object[0]), "http-"));
      configs.add(new Config(joiner.join("conf", "headerOutputField", new Object[0]), ""));
   }

   private void upgradeV3ToV4(List configs) {
      this.configsToAdd.clear();
      this.configsToRemove.clear();
      Iterator var2 = configs.iterator();

      while(var2.hasNext()) {
         Config config = (Config)var2.next();
         if (joiner.join("conf", "client", new Object[]{"requestTimeoutMillis"}).equals(config.getName())) {
            this.configsToRemove.add(config);
            this.configsToAdd.add(new Config(joiner.join("conf", "client", new Object[]{"readTimeoutMillis"}), config.getValue()));
         }
      }

      this.configsToAdd.add(new Config(joiner.join("conf", "client", new Object[]{"connectTimeoutMillis"}), "0"));
      this.configsToAdd.add(new Config(joiner.join("conf", "maxRequestCompletionSecs", new Object[0]), "60"));
      configs.removeAll(this.configsToRemove);
      configs.addAll(this.configsToAdd);
   }

   private void upgradeV4ToV5(List configs) {
      DataFormatUpgradeHelper.upgradeAvroParserWithSchemaRegistrySupport(configs);
   }

   private static void upgradeV5ToV6(List configs) {
      configs.add(new Config(joiner.join("conf", "client", new Object[]{"useOAuth2"}), false));
   }

   private void upgradeV6ToV7(List configs) {
      configs.add(new Config(joiner.join("conf", "rateLimit", new Object[0]), 0));
   }

   private void upgradeV7ToV8(List configs) {
      configs.add(new Config(joiner.join("conf", "client", new Object[]{"httpCompression"}), HttpCompressionType.NONE));
   }

   private void upgradeV8ToV9(List configs) {
      TlsConfigBeanUpgradeUtil.upgradeHttpSslConfigBeanToTlsConfigBean(configs, "conf.client.");
   }

   private void upgradeV9ToV10(List configs) {
      this.configsToAdd.clear();
      this.configsToRemove.clear();
      String key = joiner.join("conf", "rateLimit", new Object[0]);
      Iterator var3 = configs.iterator();

      while(var3.hasNext()) {
         Config config = (Config)var3.next();
         if (key.equals(config.getName())) {
            this.configsToRemove.add(config);
            this.configsToAdd.add(new Config(key, (Integer)config.getValue() == 0 ? 0 : (int)(1000.0 / (double)(Integer)config.getValue())));
         }
      }

      configs.removeAll(this.configsToRemove);
      configs.addAll(this.configsToAdd);
   }

   private void upgradeV10ToV11(List configs) {
      HttpConfigUpgraderUtil.addDefaultRequestLoggingConfigs(configs, "conf.client");
   }

   private void upgradeV11ToV12(List configs) {
      configs.add(new Config(joiner.join("conf", "multipleValuesBehavior", new Object[0]), MultipleValuesBehavior.FIRST_ONLY));
   }
}
