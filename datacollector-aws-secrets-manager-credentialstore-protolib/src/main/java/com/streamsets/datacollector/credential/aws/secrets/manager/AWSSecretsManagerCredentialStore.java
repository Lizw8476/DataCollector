package com.streamsets.datacollector.credential.aws.secrets.manager;

import com.amazonaws.auth.AWSCredentialsProvider;
import com.amazonaws.auth.AWSStaticCredentialsProvider;
import com.amazonaws.auth.BasicAWSCredentials;
import com.amazonaws.auth.DefaultAWSCredentialsProviderChain;
import com.amazonaws.secretsmanager.caching.SecretCache;
import com.amazonaws.secretsmanager.caching.SecretCacheConfiguration;
import com.amazonaws.services.secretsmanager.AWSSecretsManager;
import com.amazonaws.services.secretsmanager.AWSSecretsManagerClientBuilder;
import com.amazonaws.services.secretsmanager.model.AWSSecretsManagerException;
import com.amazonaws.services.secretsmanager.model.ResourceNotFoundException;
import com.google.common.base.Splitter;
import com.streamsets.pipeline.api.credential.CredentialStore;
import com.streamsets.pipeline.api.credential.CredentialStoreDef;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@CredentialStoreDef(
   label = "AWS Secrets Manager"
)
public class AWSSecretsManagerCredentialStore implements CredentialStore {
   private static final Logger LOG = LoggerFactory.getLogger(AWSSecretsManagerCredentialStore.class);
   public static final String NAME_KEY_SEPARATOR_PROP = "nameKey.separator";
   public static final String NAME_KEY_SEPARATOR_DEFAULT = "&";
   public static final String SEPARATOR_OPTION = "separator";
   public static final String AWS_REGION_PROP = "region";
   public static final String SECURITY_METHOD_PROP = "security.method";
   public static final String AWS_ACCESS_KEY_PROP = "access.key";
   public static final String AWS_SECRET_KEY_PROP = "secret.key";
   public static final String CACHE_MAX_SIZE_PROP = "cache.max.size";
   public static final String CACHE_TTL_MILLIS_PROP = "cache.ttl.millis";
   public static final String ALWAYS_REFRESH_OPTION = "alwaysRefresh";
   public static final String AUTH_METHOD_INSTANCE_PROFILE = "instanceProfile";
   public static final String AUTH_METHOD_ACCESS_KEYS = "accessKeys";
   private SecretCache secretCache;
   private String nameKeySeparator;
   private String region;
   private String accessKey;
   private String secretKey;
   private String securityMethod;

   public List init(CredentialStore.Context context) {
      List issues = new ArrayList();
      this.nameKeySeparator = context.getConfig("nameKey.separator");
      if (this.nameKeySeparator == null) {
         this.nameKeySeparator = "&";
      }

      this.region = context.getConfig("region");
      if (this.region == null || this.region.isEmpty()) {
         issues.add(context.createConfigIssue(Errors.AWS_SECRETS_MANAGER_CRED_STORE_00, new Object[]{"region"}));
      }

      String cacheSizeStr = context.getConfig("cache.max.size");
      int cacheSize = cacheSizeStr != null ? Integer.parseInt(cacheSizeStr) : 1024;
      String cacheTTLStr = context.getConfig("cache.ttl.millis");
      long cacheTTL = cacheTTLStr != null ? (long)Integer.parseInt(cacheTTLStr) : SecretCacheConfiguration.DEFAULT_CACHE_ITEM_TTL;
      this.securityMethod = context.getConfig("security.method");
      this.accessKey = context.getConfig("access.key");
      this.secretKey = context.getConfig("secret.key");
      if (StringUtils.isEmpty(this.securityMethod)) {
         this.securityMethod = !StringUtils.isEmpty(this.accessKey) && !StringUtils.isEmpty(this.secretKey) ? "accessKeys" : "instanceProfile";
         LOG.error("Missing security.method is not set, it will be mandatory in future release, defaulting to {}", this.securityMethod);
      }

      if (this.securityMethod.equals("accessKeys")) {
         if (StringUtils.isEmpty(this.accessKey) || StringUtils.isEmpty(this.secretKey)) {
            issues.add(context.createConfigIssue(Errors.AWS_SECRETS_MANAGER_CRED_STORE_06, new Object[0]));
         }
      } else if (!this.securityMethod.equals("instanceProfile")) {
         issues.add(context.createConfigIssue(Errors.AWS_SECRETS_MANAGER_CRED_STORE_05, new Object[0]));
      }

      if (issues.isEmpty()) {
         LOG.debug("Creating Secret Cache for region '{}'", this.region);
         this.secretCache = this.createSecretCache(cacheSize, cacheTTL);
         this.validateCredentialStoreConnection(context, issues);
      }

      return issues;
   }

   public AWSCredentialsProvider getCredentialsProvider() {
      AWSCredentialsProvider credentialsProvider = DefaultAWSCredentialsProviderChain.getInstance();
      if ("accessKeys".equals(this.securityMethod)) {
         credentialsProvider = new AWSStaticCredentialsProvider(new BasicAWSCredentials(this.accessKey, this.secretKey));
      }

      return (AWSCredentialsProvider)credentialsProvider;
   }

   protected SecretCache createSecretCache(int cacheSize, long cacheTTL) {
      AWSCredentialsProvider credentials = this.getCredentialsProvider();
      AWSSecretsManagerClientBuilder clientBuilder = (AWSSecretsManagerClientBuilder)((AWSSecretsManagerClientBuilder)AWSSecretsManagerClientBuilder.standard().withRegion(this.getRegion())).withCredentials(credentials);
      SecretCacheConfiguration cacheConf = (new SecretCacheConfiguration()).withMaxCacheSize(cacheSize).withCacheItemTTL(cacheTTL).withClient((AWSSecretsManager)clientBuilder.build());
      return new SecretCache(cacheConf);
   }

   String getRegion() {
      return this.region;
   }

   public CredentialValue get(String group, String name, String options) {
      Utils.checkNotNull(group, "group cannot be NULL");
      Utils.checkNotNull(name, "name cannot be NULL");
      if (options != null) {
         LOG.debug("Get name-key for: '{}' and options: '{}'", name, options);
      } else {
         LOG.debug("Get name-key for: '{}' and no options", name);
      }

      Map optionsMap = options != null ? Splitter.on(",").omitEmptyStrings().trimResults().withKeyValueSeparator("=").split(options) : Collections.emptyMap();
      String separator = (String)optionsMap.get("separator");
      if (separator == null) {
         separator = this.nameKeySeparator;
      }

      String[] splits = name.split(Pattern.quote(separator), 2);
      if (splits.length != 2) {
         throw new IllegalArgumentException(Utils.format("AWSSecretsManagerCredentialStore name '{}' should be '<name>{}<key>'", new Object[]{name, separator}));
      } else {
         String alwaysRefreshStr = (String)optionsMap.get("alwaysRefresh");
         boolean alwaysRefresh = alwaysRefreshStr != null && alwaysRefreshStr.equals("true");
         CredentialValue credential = new AWSSecretsManagerCredentialValue(splits[0], splits[1], alwaysRefresh, this.secretCache);
         credential.get();
         return credential;
      }
   }

   public void destroy() {
      if (this.secretCache != null) {
         this.secretCache.close();
      }

   }

   private void validateCredentialStoreConnection(CredentialStore.Context context, List issues) {
      String errorInformation;
      try {
         this.secretCache.getSecretString("test-AWSSecretsManagerCredentialStore");
      } catch (ResourceNotFoundException var5) {
      } catch (AWSSecretsManagerException var6) {
         if (!var6.getErrorCode().equals("AccessDeniedException")) {
            errorInformation = ErrorInformationRetriever.retrieveErrorCause(var6);
            LOG.error(ErrorLogFormatter.formatException(Errors.AWS_SECRETS_MANAGER_CRED_STORE_01, var6, new Object[]{errorInformation}));
            issues.add(context.createConfigIssue(Errors.AWS_SECRETS_MANAGER_CRED_STORE_01, new Object[]{errorInformation, var6}));
         }
      } catch (Exception var7) {
         errorInformation = ErrorInformationRetriever.retrieveErrorCause(var7);
         LOG.error(ErrorLogFormatter.formatException(Errors.AWS_SECRETS_MANAGER_CRED_STORE_01, var7, new Object[]{errorInformation}));
         issues.add(context.createConfigIssue(Errors.AWS_SECRETS_MANAGER_CRED_STORE_01, new Object[]{errorInformation, var7}));
      }

   }
}
