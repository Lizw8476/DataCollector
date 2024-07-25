package com.streamsets.pipeline.stage.lib.aws;

import com.amazonaws.ClientConfiguration;
import com.amazonaws.auth.AWS4Signer;
import com.amazonaws.auth.AWSCredentialsProvider;
import com.amazonaws.auth.AWSStaticCredentialsProvider;
import com.amazonaws.auth.AnonymousAWSCredentials;
import com.amazonaws.auth.BasicAWSCredentials;
import com.amazonaws.auth.DefaultAWSCredentialsProviderChain;
import com.amazonaws.auth.STSAssumeRoleSessionCredentialsProvider;
import com.amazonaws.client.builder.AwsClientBuilder;
import com.amazonaws.regions.Regions;
import com.amazonaws.services.securitytoken.AWSSecurityTokenService;
import com.amazonaws.services.securitytoken.AWSSecurityTokenServiceClientBuilder;
import com.amazonaws.services.securitytoken.model.Tag;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.credential.CredentialValue;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import org.apache.commons.lang3.StringUtils;

public class AWSUtil {
   private static final String WILDCARD_PATTERN = ".*[*?].*";
   private static final String USER_PRINCIPAL = "streamsets/principal";
   private static final String GROUP_PRINCIPAL = "streamsets/groups";
   private static final int MILLIS = 1000;
   public static final String STS_ENDPOINT = "sts.%s.amazonaws.com";
   public static final int MAX_VALUE_TAG_LENGTH = 256;

   private AWSUtil() {
   }

   public static AWSCredentialsProvider getCredentialsProvider(AWSConfig config, ProxyConfig proxyConfig, Stage.Context context, Regions region, String endpoint) {
      AWSCredentialsProvider credentialsProvider = DefaultAWSCredentialsProviderChain.getInstance();
      String accessKeyId = config.awsAccessKeyId != null ? config.awsAccessKeyId.get() : null;
      String secretAccessKey = config.awsSecretAccessKey != null ? config.awsSecretAccessKey.get() : null;
      switch (config.credentialMode) {
         case WITH_CREDENTIALS:
            if (!StringUtils.isEmpty(accessKeyId) && !StringUtils.isEmpty(secretAccessKey)) {
               credentialsProvider = new AWSStaticCredentialsProvider(new BasicAWSCredentials(accessKeyId, secretAccessKey));
            }
         case WITH_IAM_ROLES:
         default:
            break;
         case WITH_ANONYMOUS_CREDENTIALS:
            credentialsProvider = new AWSStaticCredentialsProvider(new AnonymousAWSCredentials());
      }

      if (config.isAssumeRole) {
         credentialsProvider = getSTSAssumeRoleSessionCredentialsProvider((AWSCredentialsProvider)credentialsProvider, region, endpoint, proxyConfig, config, context);
      }

      return (AWSCredentialsProvider)credentialsProvider;
   }

   public static STSAssumeRoleSessionCredentialsProvider getSTSAssumeRoleSessionCredentialsProvider(AWSCredentialsProvider credentialsProvider, Regions region, String endpoint, ProxyConfig proxyConfig, AWSConfig config, Stage.Context context) {
      AWSSecurityTokenServiceClientBuilder awsSecurityTokenServiceClientBuilder = (AWSSecurityTokenServiceClientBuilder)AWSSecurityTokenServiceClientBuilder.standard().withCredentials(credentialsProvider);
      if (region == null) {
         awsSecurityTokenServiceClientBuilder.withEndpointConfiguration(new AwsClientBuilder.EndpointConfiguration(endpoint, null));
      } else {
         awsSecurityTokenServiceClientBuilder.withEndpointConfiguration(new AwsClientBuilder.EndpointConfiguration(String.format("sts.%s.amazonaws.com", region.getName()), region.getName()));
      }

      if (proxyConfig != null && proxyConfig.useProxy) {
         awsSecurityTokenServiceClientBuilder.withClientConfiguration(getClientConfiguration(proxyConfig));
      }

      STSAssumeRoleSessionCredentialsProvider.Builder builder = (new STSAssumeRoleSessionCredentialsProvider.Builder(config.roleARN.get(), config.roleSessionName.isEmpty() ? UUID.randomUUID().toString() : config.roleSessionName)).withRoleSessionDurationSeconds(config.sessionDuration).withStsClient((AWSSecurityTokenService)awsSecurityTokenServiceClientBuilder.build());
      if (!StringUtils.isBlank(config.externalID)) {
         builder.withExternalId(config.externalID);
      }

      if (config.setSessionTags) {
         List tagsList = new ArrayList();
         tagsList.add((new Tag()).withKey("streamsets/principal").withValue(context.getUserContext().getUser()));
         if (!context.getUserContext().getGroups().isEmpty()) {
            String[] groups = String.join("/", context.getUserContext().getGroups()).split("(?<=\\G.{256})");

            for(int i = 0; i < groups.length; ++i) {
               String groupKey = "streamsets/groups" + (i > 0 ? Integer.toString(i) : "");
               tagsList.add((new Tag()).withKey(groupKey).withValue(groups[i]));
            }
         }

         builder.withSessionTags(tagsList);
      }

      return builder.build();
   }

   public static AWSCredentialsProvider getCredentialsProvider(AWSCredentialMode credentialMode, String accessKeyId, String secretAccessKey) {
      AWSCredentialsProvider credentialsProvider = DefaultAWSCredentialsProviderChain.getInstance();
      if (credentialMode != null) {
         switch (credentialMode) {
            case WITH_CREDENTIALS:
               if (!StringUtils.isEmpty(accessKeyId) && !StringUtils.isEmpty(secretAccessKey)) {
                  credentialsProvider = new AWSStaticCredentialsProvider(new BasicAWSCredentials(accessKeyId, secretAccessKey));
               }
            case WITH_IAM_ROLES:
            default:
               break;
            case WITH_ANONYMOUS_CREDENTIALS:
               credentialsProvider = new AWSStaticCredentialsProvider(new AnonymousAWSCredentials());
         }
      }

      return (AWSCredentialsProvider)credentialsProvider;
   }

   public static Regions getRegion(AwsRegion awsRegion, String endpoint) {
      Regions region = null;
      if (awsRegion.equals(AwsRegion.OTHER)) {
         String regionID = getRegionIdFromEndpoint(endpoint);
         if (regionID != null) {
            region = Regions.fromName(regionID);
         }
      } else {
         region = Regions.fromName(awsRegion.getId().toLowerCase());
      }

      return region;
   }

   private static String getRegionIdFromEndpoint(String endpoint) {
      AwsRegion[] var1 = AwsRegion.values();
      int var2 = var1.length;

      for(int var3 = 0; var3 < var2; ++var3) {
         AwsRegion region = var1[var3];
         if (endpoint.contains(region.getId())) {
            return region.getId();
         }
      }

      return null;
   }

   public static ClientConfiguration getClientConfiguration(ProxyConfig config) {
      ClientConfiguration clientConfig = new ClientConfiguration();
      clientConfig.setUseTcpKeepAlive(true);
      clientConfig.setConnectionTimeout(config.connectionTimeout * 1000);
      clientConfig.setSocketTimeout(config.socketTimeout * 1000);
      clientConfig.withMaxErrorRetry(config.retryCount);
      if (config.useProxy && config.proxyHost != null && !config.proxyHost.isEmpty()) {
         clientConfig.setProxyHost(config.proxyHost);
         clientConfig.setProxyPort(config.proxyPort);
         if (config.proxyUser != null && !config.proxyUser.get().isEmpty()) {
            clientConfig.setProxyUsername(config.proxyUser.get());
         }

         if (config.proxyPassword != null && !config.proxyPassword.get().isEmpty()) {
            clientConfig.setProxyPassword(config.proxyPassword.get());
         }

         if (config.proxyDomain != null && !config.proxyDomain.isEmpty()) {
            clientConfig.setProxyDomain(config.proxyDomain);
         }

         if (config.proxyWorkstation != null && !config.proxyWorkstation.isEmpty()) {
            clientConfig.setProxyWorkstation(config.proxyWorkstation);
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
            case "s3ConfigBean.s3Config.accessKeyId":
               configsToRemove.add(config);
               configsToAdd.add(new Config("s3ConfigBean.s3Config.awsConfig.awsAccessKeyId", config.getValue()));
               break;
            case "s3ConfigBean.s3Config.secretAccessKey":
               configsToRemove.add(config);
               configsToAdd.add(new Config("s3ConfigBean.s3Config.awsConfig.awsSecretAccessKey", config.getValue()));
               break;
            case "s3TargetConfigBean.s3Config.accessKeyId":
               configsToRemove.add(config);
               configsToAdd.add(new Config("s3TargetConfigBean.s3Config.awsConfig.awsAccessKeyId", config.getValue()));
               break;
            case "s3TargetConfigBean.s3Config.secretAccessKey":
               configsToRemove.add(config);
               configsToAdd.add(new Config("s3TargetConfigBean.s3Config.awsConfig.awsSecretAccessKey", config.getValue()));
               break;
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

   public static String normalizePrefix(String prefix, String delimiter) {
      if (prefix != null) {
         if (prefix.startsWith(delimiter)) {
            prefix = prefix.substring(delimiter.length());
         }

         if (!prefix.isEmpty() && !prefix.endsWith(delimiter)) {
            prefix = prefix + delimiter;
         }
      }

      return prefix;
   }

   public static boolean containsWildcard(String key) {
      return key.matches(".*[*?].*");
   }

   public static AWSCredentialsProvider getCredentialsProvider(CredentialValue accessKeyId, CredentialValue secretKey) {
      Object credentialsProvider;
      if (accessKeyId != null && secretKey != null && !accessKeyId.get().isEmpty() && !secretKey.get().isEmpty()) {
         credentialsProvider = new AWSStaticCredentialsProvider(new BasicAWSCredentials(accessKeyId.get(), secretKey.get()));
      } else {
         credentialsProvider = new DefaultAWSCredentialsProviderChain();
      }

      return (AWSCredentialsProvider)credentialsProvider;
   }

   public static AwsRequestSigningApacheInterceptor getAwsSigV4Interceptor(String awsServiceName, AwsRegion awsRegion, String otherEndpoint, CredentialValue awsAccessKeyId, CredentialValue awsSecretAccessKey) {
      AWS4Signer signer = new AWS4Signer();
      signer.setServiceName(awsServiceName);
      if (awsRegion == AwsRegion.OTHER) {
         if (otherEndpoint == null || otherEndpoint.isEmpty()) {
            return null;
         }

         signer.setRegionName(otherEndpoint);
      } else {
         signer.setRegionName(awsRegion.getId());
      }

      return new AwsRequestSigningApacheInterceptor(awsServiceName, signer, getCredentialsProvider(awsAccessKeyId, awsSecretAccessKey));
   }
}
