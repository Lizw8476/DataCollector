package com.streamsets.pipeline.stage.util.tls;

import com.google.common.base.Strings;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.config.upgrade.UpgraderUtils;
import java.util.Iterator;
import java.util.List;

public class TlsConfigBeanUpgradeUtil {
   public static void upgradeHttpSslConfigBeanToTlsConfigBean(List configs, String configPrefix) {
      String newTrustStorePath = configPrefix + "tlsConfig.trustStoreFilePath";
      String newKeyStorePath = configPrefix + "tlsConfig.keyStoreFilePath";
      UpgraderUtils.moveAllTo(configs, new String[]{configPrefix + "sslConfig.trustStorePath", newTrustStorePath, configPrefix + "sslConfig.trustStorePassword", configPrefix + "tlsConfig.trustStorePassword", configPrefix + "sslConfig.keyStorePath", newKeyStorePath, configPrefix + "sslConfig.keyStorePassword", configPrefix + "tlsConfig.keyStorePassword"});
      boolean hasKeyStore = false;
      boolean hasTrustStore = false;
      Iterator var6 = configs.iterator();

      while(var6.hasNext()) {
         Config config = (Config)var6.next();
         if (newKeyStorePath.equals(config.getName())) {
            hasKeyStore = !Strings.isNullOrEmpty((String)config.getValue());
         } else if (newTrustStorePath.equals(config.getName())) {
            hasTrustStore = !Strings.isNullOrEmpty((String)config.getValue());
         }
      }

      configs.add(new Config(configPrefix + "tlsConfig.tlsEnabled", hasTrustStore || hasKeyStore));
   }

   public static void upgradeRawKeyStoreConfigsToTlsConfigBean(List configs, String configPrefix, String keyStorePathProperty, String keyStorePasswordProperty, String oldSslEnabledProperty, String newTlsEnabledProperty) {
      upgradeRawStoreConfigsToTlsConfigBean(configs, configPrefix, keyStorePathProperty, keyStorePasswordProperty, oldSslEnabledProperty, newTlsEnabledProperty, "key");
   }

   public static void upgradeRawTrustStoreConfigsToTlsConfigBean(List configs, String configPrefix, String trustStorePathProperty, String trustStorePasswordProperty, String oldSslEnabledProperty, String newTlsEnabledProperty) {
      upgradeRawStoreConfigsToTlsConfigBean(configs, configPrefix, trustStorePathProperty, trustStorePasswordProperty, oldSslEnabledProperty, newTlsEnabledProperty, "trust");
   }

   private static void upgradeRawStoreConfigsToTlsConfigBean(List configs, String configPrefix, String storePathProperty, String storePasswordProperty, String oldSslEnabledProperty, String newTlsEnabledProperty, String storeType) {
      String newStorePath = String.format("%stlsConfigBean.%sStoreFilePath", configPrefix, storeType);
      String newTlsEnabled = String.format("%stlsConfigBean.%s", configPrefix, newTlsEnabledProperty);
      UpgraderUtils.moveAllTo(configs, new String[]{configPrefix + oldSslEnabledProperty, newTlsEnabled, configPrefix + storePathProperty, newStorePath, configPrefix + storePasswordProperty, String.format("%stlsConfigBean.%sStorePassword", configPrefix, storeType)});
   }
}
