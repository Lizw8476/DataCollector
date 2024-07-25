package com.streamsets.pipeline.lib.kafka;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.lib.kafka.connection.KafkaSecurityConfig;
import com.streamsets.pipeline.lib.kafka.connection.KafkaSecurityOptions;
import com.streamsets.pipeline.lib.kafka.connection.SaslMechanisms;
import com.streamsets.pipeline.lib.kafka.connection.SecurityPropertyConfig;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class KafkaSecurityUtil {
   private static final String SECURITY_PROTOCOL = "security.protocol";
   private static final String KRB_SERVICE_NAME = "sasl.kerberos.service.name";
   private static final String SASL_MECHANISM = "sasl.mechanism";
   private static final String TRUSTSTORE_LOCATION = "ssl.truststore.location";
   private static final String TRUSTSTORE_PASSWORD = "ssl.truststore.password";
   private static final String TRUSTSTORE_TYPE = "ssl.truststore.type";
   private static final String KEYSTORE_LOCATION = "ssl.keystore.location";
   private static final String KEYSTORE_PASSWORD = "ssl.keystore.password";
   private static final String KEY_PASSWORD = "ssl.key.password";
   private static final String KEYSTORE_TYPE = "ssl.keystore.type";
   private static final String ENABLED_PROTOCOLS = "ssl.enabled.protocols";

   public static void addSecurityConfigs(KafkaSecurityConfig securityConfig, Map configMap, boolean overrideConfigurations) {
      if (securityConfig.securityOption != null) {
         if (securityConfig.securityOption.equals(KafkaSecurityOptions.CUSTOM)) {
            Iterator var3 = securityConfig.customSecurityProperties.iterator();

            while(var3.hasNext()) {
               SecurityPropertyConfig securityProperty = (SecurityPropertyConfig)var3.next();
               putConfig(configMap, overrideConfigurations, securityProperty.key, securityProperty.value.get());
            }
         } else {
            putConfig(configMap, overrideConfigurations, "security.protocol", securityConfig.securityOption.getProtocol());
            if (securityConfig.securityOption.isOneOf(new KafkaSecurityOptions[]{KafkaSecurityOptions.SSL, KafkaSecurityOptions.SSL_AUTH, KafkaSecurityOptions.SASL_SSL})) {
               putConfig(configMap, overrideConfigurations, "ssl.enabled.protocols", securityConfig.enabledProtocols);
               putConfig(configMap, overrideConfigurations, "ssl.truststore.location", securityConfig.truststoreFile);
               putConfig(configMap, overrideConfigurations, "ssl.truststore.password", securityConfig.truststorePassword.get());
               putConfig(configMap, overrideConfigurations, "ssl.truststore.type", securityConfig.truststoreType.getLabel());
               if (securityConfig.securityOption.equals(KafkaSecurityOptions.SSL_AUTH)) {
                  putConfig(configMap, overrideConfigurations, "ssl.keystore.location", securityConfig.keystoreFile);
                  putConfig(configMap, overrideConfigurations, "ssl.keystore.password", securityConfig.keystorePassword.get());
                  putConfig(configMap, overrideConfigurations, "ssl.key.password", securityConfig.keyPassword.get());
                  putConfig(configMap, overrideConfigurations, "ssl.keystore.type", securityConfig.keystoreType.getLabel());
               }
            }

            if (securityConfig.securityOption.isOneOf(new KafkaSecurityOptions[]{KafkaSecurityOptions.SASL_PLAINTEXT, KafkaSecurityOptions.SASL_SSL})) {
               putConfig(configMap, overrideConfigurations, "sasl.mechanism", securityConfig.saslMechanism.getMechanism());
               if (securityConfig.saslMechanism.isOneOf(new SaslMechanisms[]{SaslMechanisms.GSSAPI})) {
                  putConfig(configMap, overrideConfigurations, "sasl.kerberos.service.name", securityConfig.kerberosServiceName);
               }
            }
         }
      }

   }

   public static void validateCustomProperties(KafkaSecurityConfig securityConfig, String securityConfigGroupName, String configName, List issues, Stage.Context context) {
      if (securityConfig.securityOption != null && securityConfig.securityOption.equals(KafkaSecurityOptions.CUSTOM)) {
         boolean validCustomProperties = true;
         if (securityConfig.customSecurityProperties.isEmpty()) {
            validCustomProperties = false;
         } else {
            Iterator var6 = securityConfig.customSecurityProperties.iterator();

            while(var6.hasNext()) {
               SecurityPropertyConfig securityPropertyConfig = (SecurityPropertyConfig)var6.next();
               if (securityPropertyConfig.key.isEmpty()) {
                  validCustomProperties = false;
                  break;
               }
            }
         }

         if (!validCustomProperties) {
            issues.add(context.createConfigIssue(securityConfigGroupName, configName, KafkaErrors.KAFKA_15, new Object[0]));
         }
      }

   }

   public static void validateAdditionalProperties(KafkaSecurityConfig securityConfig, Map additionalProperties, boolean overrideConfigurations, String configGroupName, String configName, List issues, Stage.Context context) {
      if (securityConfig.securityOption != null) {
         List forbiddenProperties = new ArrayList();
         forbiddenProperties.add("security.protocol");
         if (securityConfig.securityOption.isOneOf(new KafkaSecurityOptions[]{KafkaSecurityOptions.SSL, KafkaSecurityOptions.SSL_AUTH, KafkaSecurityOptions.SASL_SSL})) {
            forbiddenProperties.addAll(Arrays.asList("ssl.truststore.type", "ssl.truststore.location", "ssl.truststore.password", "ssl.enabled.protocols"));
            if (securityConfig.securityOption.equals(KafkaSecurityOptions.SSL_AUTH)) {
               forbiddenProperties.addAll(Arrays.asList("ssl.keystore.type", "ssl.keystore.location", "ssl.keystore.password", "ssl.key.password"));
            }
         }

         if (securityConfig.securityOption.isOneOf(new KafkaSecurityOptions[]{KafkaSecurityOptions.SASL_PLAINTEXT, KafkaSecurityOptions.SASL_SSL})) {
            forbiddenProperties.add("sasl.kerberos.service.name");
            forbiddenProperties.add("sasl.mechanism");
         }

         forbiddenProperties.retainAll(additionalProperties.keySet());
         if (!overrideConfigurations && !forbiddenProperties.isEmpty()) {
            issues.add(context.createConfigIssue(configGroupName, configName, KafkaErrors.KAFKA_14, new Object[]{String.join(", ", forbiddenProperties)}));
         }
      }

   }

   private static void putConfig(Map configs, boolean overrideConfigurations, String key, String value) {
      if (!configs.containsKey(key) || !overrideConfigurations) {
         configs.put(key, value);
      }

   }
}
