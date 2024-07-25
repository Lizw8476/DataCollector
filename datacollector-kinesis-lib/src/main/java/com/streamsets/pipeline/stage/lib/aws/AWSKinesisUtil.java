package com.streamsets.pipeline.stage.lib.aws;

import com.amazonaws.ClientConfiguration;
import com.amazonaws.auth.AWSCredentialsProvider;
import com.amazonaws.auth.AWSStaticCredentialsProvider;
import com.amazonaws.auth.BasicAWSCredentials;
import com.amazonaws.auth.DefaultAWSCredentialsProviderChain;
import com.amazonaws.regions.Regions;
import com.amazonaws.retry.RetryMode;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.lib.kinesis.AdditionalClientConfiguration;
import com.streamsets.pipeline.stage.lib.kinesis.Errors;
import com.streamsets.pipeline.stage.origin.kinesis.Groups;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AWSKinesisUtil {
   private static final Logger LOG = LoggerFactory.getLogger(AWSKinesisUtil.class);
   private static final int MILLIS = 1000;

   private AWSKinesisUtil() {
   }

   public static AWSCredentialsProvider getCredentialsProvider(AWSConfig config, Stage.Context context, Regions region, String endpoint) {
      AWSCredentialsProvider credentialsProvider = DefaultAWSCredentialsProviderChain.getInstance();
      String accessKeyId = config.awsAccessKeyId != null ? config.awsAccessKeyId.get() : null;
      String secretAccessKey = config.awsSecretAccessKey != null ? config.awsSecretAccessKey.get() : null;
      if (config.credentialMode.equals(AWSCredentialMode.WITH_CREDENTIALS) && !StringUtils.isEmpty(accessKeyId) && !StringUtils.isEmpty(secretAccessKey)) {
         credentialsProvider = new AWSStaticCredentialsProvider(new BasicAWSCredentials(accessKeyId, secretAccessKey));
      }

      if (config.isAssumeRole) {
         credentialsProvider = AWSUtil.getSTSAssumeRoleSessionCredentialsProvider((AWSCredentialsProvider)credentialsProvider, region, endpoint, null, config, context);
      }

      return (AWSCredentialsProvider)credentialsProvider;
   }

   public static ClientConfiguration getClientConfiguration(ProxyConfig config) {
      ClientConfiguration clientConfig = new ClientConfiguration();
      clientConfig.setConnectionTimeout(config.connectionTimeout * 1000);
      clientConfig.setSocketTimeout(config.socketTimeout * 1000);
      clientConfig.withMaxErrorRetry(config.retryCount);
      if (config.useProxy && config.proxyHost != null && !config.proxyHost.isEmpty()) {
         clientConfig.setProxyHost(config.proxyHost);
         clientConfig.setProxyPort(config.proxyPort);
         if (config.proxyUser != null && !config.proxyUser.get().isEmpty()) {
            clientConfig.setProxyUsername(config.proxyUser.get());
         }

         if (config.proxyPassword != null) {
            clientConfig.setProxyPassword(config.proxyPassword.get());
         }
      }

      return clientConfig;
   }

   public static void renameAWSCredentialsConfigs(List configs) {
      List configsToRemove = new ArrayList();
      List configsToAdd = new ArrayList();
      Iterator var3 = configs.iterator();

      while(var3.hasNext()) {
         Config config = (Config)var3.next();
         switch (config.getName()) {
            case "kinesisConfig.awsAccessKeyId":
               configsToRemove.add(config);
               configsToAdd.add(new Config("kinesisConfig.awsConfig.awsAccessKeyId", config.getValue()));
               break;
            case "kinesisConfig.awsSecretAccessKey":
               configsToRemove.add(config);
               configsToAdd.add(new Config("kinesisConfig.awsConfig.awsSecretAccessKey", config.getValue()));
         }
      }

      configs.removeAll(configsToRemove);
      configs.addAll(configsToAdd);
   }

   public static void addAdditionalClientConfiguration(ClientConfiguration conf, Map additionalConfiguration, List issues, Stage.Context context) {
      Iterator var4 = additionalConfiguration.entrySet().iterator();

      while(var4.hasNext()) {
         Map.Entry property = (Map.Entry)var4.next();

         try {
            switch (AdditionalClientConfiguration.getName((String)property.getKey())) {
               case USER_AGENT_PREFIX:
                  conf.setUserAgentPrefix((String)property.getValue());
                  break;
               case USER_AGENT_SUFFIX:
                  conf.setUserAgentSuffix((String)property.getValue());
                  break;
               case MAX_CONNECTIONS:
                  conf.setMaxConnections(Integer.parseInt((String)property.getValue()));
                  break;
               case REQUEST_TIMEOUT:
                  conf.setRequestTimeout(Integer.parseInt((String)property.getValue()));
                  break;
               case CLIENT_EXECUTION_TIMEOUT:
                  conf.setClientExecutionTimeout(Integer.parseInt((String)property.getValue()));
                  break;
               case THROTTLE_RETRIES:
                  conf.withThrottledRetries(Boolean.parseBoolean((String)property.getValue()));
                  break;
               case CONNECTION_MAX_IDLE_MILLIS:
                  conf.setConnectionMaxIdleMillis(Long.parseLong((String)property.getValue()));
                  break;
               case VALIDATE_AFTER_INACTIVITY_MILLIS:
                  conf.setValidateAfterInactivityMillis(Integer.parseInt((String)property.getValue()));
                  break;
               case USE_EXPECT_CONTINUE:
                  conf.setUseExpectContinue(Boolean.parseBoolean((String)property.getValue()));
                  break;
               case MAX_CONSECUTIVE_RETRIES_BEFORE_THROTTLING:
                  conf.setMaxConsecutiveRetriesBeforeThrottling(Integer.parseInt((String)property.getValue()));
                  break;
               case RETRY_MODE:
                  RetryMode retryMode = RetryMode.fromName((String)property.getValue());
                  conf.setRetryMode(retryMode);
                  break;
               default:
                  LOG.error(Errors.KINESIS_21.getMessage(), property.getKey());
            }
         } catch (IllegalArgumentException var7) {
            LOG.error(Utils.format(Errors.KINESIS_25.getMessage(), new Object[]{var7.toString()}), var7);
            issues.add(context.createConfigIssue(Groups.KINESIS.name(), "kinesisConfig.kinesisConsumerConfigs", Errors.KINESIS_25, new Object[]{var7.toString()}));
         }
      }

   }
}
