package com.streamsets.pipeline.config.upgrade;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageUpgrader;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import org.mockito.Mockito;

public class KafkaSecurityUpgradeHelper {
   public static void upgradeKafkaSecurityConfigsAndAssert(StageUpgrader upgrader, int fromVersion, String stageConfigPath, String kafkaConfigsPropertyName, String brokerUriConfigName, String keystoreFile, String consumerConfigSecurityProtocol, String expectedSecurityOption) {
      StageUpgrader.Context context = (StageUpgrader.Context)Mockito.mock(StageUpgrader.Context.class);
      ((StageUpgrader.Context)Mockito.doReturn(fromVersion).when(context)).getFromVersion();
      ((StageUpgrader.Context)Mockito.doReturn(fromVersion + 1).when(context)).getToVersion();
      List configs = new LinkedList();
      List kafkaClientConfigs = new LinkedList();
      kafkaClientConfigs.add(createKeyValueConfigMap("security.protocol", consumerConfigSecurityProtocol));
      kafkaClientConfigs.add(createKeyValueConfigMap("sasl.kerberos.service.name", "kafka"));
      kafkaClientConfigs.add(createKeyValueConfigMap("ssl.truststore.type", "JKS"));
      kafkaClientConfigs.add(createKeyValueConfigMap("ssl.truststore.location", "/tmp/truststore"));
      kafkaClientConfigs.add(createKeyValueConfigMap("ssl.truststore.password", "trustpwd"));
      kafkaClientConfigs.add(createKeyValueConfigMap("ssl.keystore.type", "PKCS12"));
      kafkaClientConfigs.add(createKeyValueConfigMap("ssl.keystore.location", keystoreFile));
      kafkaClientConfigs.add(createKeyValueConfigMap("ssl.keystore.password", "keystpwd"));
      kafkaClientConfigs.add(createKeyValueConfigMap("ssl.key.password", "keypwd"));
      kafkaClientConfigs.add(createKeyValueConfigMap("ssl.enabled.protocols", "TlSv1.2, TLSv1.3"));
      String kafkaConfigsPath = stageConfigPath + "." + kafkaConfigsPropertyName;
      configs.add(new Config(kafkaConfigsPath, Collections.unmodifiableList(kafkaClientConfigs)));
      configs.add(new Config(stageConfigPath + ".provideKeytab", true));
      configs.add(new Config(stageConfigPath + ".userKeytab", "userKeytab"));
      configs.add(new Config(stageConfigPath + ".userPrincipal", "sdc/sdc@CLUSTER"));
      configs.add(new Config(stageConfigPath + "." + brokerUriConfigName, "localhost:9092"));
      List upgradedConfigs = upgrader.upgrade(configs, context);
      UpgraderTestUtils.assertExists(upgradedConfigs, stageConfigPath + ".connectionConfig.connection.securityConfig.securityOption", expectedSecurityOption);
      UpgraderTestUtils.assertExists(upgradedConfigs, stageConfigPath + ".connectionConfig.connection.securityConfig.kerberosServiceName", "kafka");
      UpgraderTestUtils.assertExists(upgradedConfigs, stageConfigPath + ".connectionConfig.connection.securityConfig.provideKeytab", true);
      UpgraderTestUtils.assertExists(upgradedConfigs, stageConfigPath + ".connectionConfig.connection.securityConfig.userKeytab", "userKeytab");
      UpgraderTestUtils.assertExists(upgradedConfigs, stageConfigPath + ".connectionConfig.connection.securityConfig.userPrincipal", "sdc/sdc@CLUSTER");
      UpgraderTestUtils.assertExists(upgradedConfigs, stageConfigPath + ".connectionConfig.connection.securityConfig.truststoreType", "JKS");
      UpgraderTestUtils.assertExists(upgradedConfigs, stageConfigPath + ".connectionConfig.connection.securityConfig.truststoreFile", "/tmp/truststore");
      UpgraderTestUtils.assertExists(upgradedConfigs, stageConfigPath + ".connectionConfig.connection.securityConfig.truststorePassword", "trustpwd");
      UpgraderTestUtils.assertExists(upgradedConfigs, stageConfigPath + ".connectionConfig.connection.securityConfig.keystoreType", "PKCS12");
      UpgraderTestUtils.assertExists(upgradedConfigs, stageConfigPath + ".connectionConfig.connection.securityConfig.keystoreFile", keystoreFile);
      UpgraderTestUtils.assertExists(upgradedConfigs, stageConfigPath + ".connectionConfig.connection.securityConfig.keystorePassword", "keystpwd");
      UpgraderTestUtils.assertExists(upgradedConfigs, stageConfigPath + ".connectionConfig.connection.securityConfig.keyPassword", "keypwd");
      UpgraderTestUtils.assertExists(upgradedConfigs, stageConfigPath + ".connectionConfig.connection.securityConfig.enabledProtocols", "TlSv1.2, TLSv1.3");
      UpgraderTestUtils.assertExists(upgradedConfigs, stageConfigPath + ".connectionConfig.connection.metadataBrokerList", "localhost:9092");
      UpgraderTestUtils.assertExists(upgradedConfigs, kafkaConfigsPath, Collections.emptyList());
   }

   public static void testUpgradeSecurityOptions(StageUpgrader upgrader, int fromVersion, String stageConfigPath, String kafkaConfigsPropertyName, String brokerUriConfigName) {
      String[][] cases = new String[][]{{"", "SSL", "SSL"}, {"/tmp/keystore", "SSL", "SSL_AUTH"}, {"/tmp/keystore", "SASL_PLAINTEXT", "SASL_PLAINTEXT"}, {"", "", "PLAINTEXT"}};
      String[][] var6 = cases;
      int var7 = cases.length;

      for(int var8 = 0; var8 < var7; ++var8) {
         String[] testCase = var6[var8];
         String keystore = testCase[0];
         String consumerConfigSecurityProtocol = testCase[1];
         String expectedSecurityOption = testCase[2];
         upgradeKafkaSecurityConfigsAndAssert(upgrader, fromVersion, stageConfigPath, kafkaConfigsPropertyName, brokerUriConfigName, keystore, consumerConfigSecurityProtocol, expectedSecurityOption);
      }

   }

   public static Map createKeyValueConfigMap(String key, String value) {
      Map returnMap = new HashMap();
      returnMap.put("key", key);
      returnMap.put("value", value);
      return Collections.unmodifiableMap(returnMap);
   }
}
