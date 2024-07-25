package com.streamsets.datacollector.credential.thycotic;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Joiner;
import com.google.common.base.Preconditions;
import com.google.common.base.Splitter;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.streamsets.datacollector.credential.thycotic.api.AuthRenewalTask;
import com.streamsets.datacollector.credential.thycotic.api.GetThycoticSecrets;
import com.streamsets.datacollector.thycotic.SslOptionsBuilder;
import com.streamsets.datacollector.thycotic.SslVerification;
import com.streamsets.datacollector.thycotic.ThycoticConfiguration;
import com.streamsets.datacollector.thycotic.ThycoticConfigurationBuilder;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.credential.CredentialStore;
import com.streamsets.pipeline.api.credential.CredentialStoreDef;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@CredentialStoreDef(
   label = "Thycotic Secret Server"
)
public class ThycoticCredentialStore implements CredentialStore {
   private static final Logger LOG = LoggerFactory.getLogger(ThycoticCredentialStore.class);
   @VisibleForTesting
   private static final String GRANT_TYPE = "password";
   protected static final String DELIMITER_FOR_CACHE_KEY = "\n";
   public static final String FIELD_KEY_SEPARATOR_PROP = "nameSeparator";
   public static final String FIELD_KEY_SEPARATOR_DEFAULT = "-";
   public static final String CACHE_EXPIRATION_PROP = "cache.inactivityExpiration.seconds";
   public static final long CACHE_EXPIRATION_DEFAULT;
   public static final String CREDENTIAL_REFRESH_PROP = "credential.refresh.seconds";
   public static final long CREDENTIAL_REFRESH_DEFAULT;
   public static final String CREDENTIAL_RETRY_PROP = "credential.retry.seconds";
   public static final long CREDENTIAL_RETRY_DEFAULT;
   public static final String THYCOTIC_SECRET_SERVER_URL = "url";
   public static final String THYCOTIC_SECRET_SERVER_USERNAME = "username";
   public static final String THYCOTIC_SECRET_SERVER_PASSWORD = "password";
   public static final String REFRESH_OPTION = "refresh";
   public static final String RETRY_OPTION = "retry";
   private static final String OPEN_TIMEOUT = "open.timeout";
   private static final String READ_TIMEOUT = "read.timeout";
   private static final String SSL_ENABLED_PROTOCOLS = "ssl.enabled.protocols";
   private static final String SSL_TRUSTSTORE_FILE = "ssl.truststore.file";
   private static final String SSL_TRUSTSTORE_PASSWORD = "ssl.truststore.password";
   private static final String SSL_VERIFY = "ssl.verify";
   private static final String SSL_TIMEOUT = "ssl.timeout";
   private static final String TIMEOUT = "timeout";
   private ThycoticConfiguration config;
   private CloseableHttpClient httpclient;
   private GetThycoticSecrets secret;
   private AuthRenewalTask authRenewal;
   private Configuration configuration;
   private CredentialStore.Context context;
   private String secretServerUrl;
   private String username;
   private String password;
   private LoadingCache credentialCache;
   private long credentialRefresh;
   private long credentialRetry;
   private long cacheExpirationSeconds;

   public List init(CredentialStore.Context context) {
      this.context = context;
      List issues = new ArrayList();
      this.secret = new GetThycoticSecrets();
      this.httpclient = HttpClients.createDefault();
      this.configuration = this.getConfiguration();
      this.config = this.getConfig(this.configuration);
      new SslVerification(this.config);
      this.secretServerUrl = context.getConfig("url");
      this.username = context.getConfig("username");
      this.password = context.getConfig("password");
      if (this.secretServerUrl == null || this.secretServerUrl.isEmpty()) {
         issues.add(context.createConfigIssue(Errors.THYCOTIC_00, new Object[]{"url"}));
      }

      if (this.username == null || this.username.isEmpty()) {
         issues.add(context.createConfigIssue(Errors.THYCOTIC_00, new Object[]{"username"}));
      }

      if (this.password == null || this.password.isEmpty()) {
         issues.add(context.createConfigIssue(Errors.THYCOTIC_00, new Object[]{"password"}));
      }

      if (issues.isEmpty()) {
         this.authRenewal = new AuthRenewalTask(this.getClient(), this.secretServerUrl, this.username, this.password);
         if (!this.checkSecretServerConnection()) {
            String wrongUrl = context.getConfig("url");
            issues.add(context.createConfigIssue(Errors.THYCOTIC_02, new Object[]{wrongUrl}));
         }
      }

      if (issues.isEmpty()) {
         this.cacheExpirationSeconds = this.configuration.get("cache.inactivityExpiration.seconds", CACHE_EXPIRATION_DEFAULT);
         this.credentialCache = CacheBuilder.newBuilder().expireAfterAccess(this.getCacheExpirationSeconds(), TimeUnit.SECONDS).build(new CacheLoader() {
            public CredentialValue load(String key) {
               return ThycoticCredentialStore.this.createCredentialValue(key);
            }
         });
         this.credentialRefresh = this.configuration.get("credential.refresh.seconds", CREDENTIAL_REFRESH_DEFAULT);
         this.credentialRetry = this.configuration.get("credential.retry.seconds", CREDENTIAL_RETRY_DEFAULT);
         LOG.debug("Store '{}' credential refresh '{}'ms, retry '{}'ms", new Object[]{context.getId(), this.getCredentialRefreshSeconds(), this.getCredentialRetrySeconds()});
      }

      return issues;
   }

   @VisibleForTesting
   protected boolean checkSecretServerConnection() {
      try {
         String authToken = this.authRenewal.fetchAccessToken();
         if (authToken != null) {
            return true;
         }
      } catch (Exception var2) {
         LOG.debug("Error in connecting to the Secret Server: ", var2);
      }

      return false;
   }

   @VisibleForTesting
   protected Configuration getConfiguration() {
      return new Configuration(this.context);
   }

   protected ThycoticConfiguration getConfig(Configuration configuration) {
      return ThycoticConfigurationBuilder.newThycoticConfiguration().withAddress(configuration.get("url", "http://localhost:18630")).withOpenTimeout(configuration.get("open.timeout", 0)).withReadTimeout(configuration.get("read.timeout", 0)).withSslOptions(SslOptionsBuilder.newSslOptions().withEnabledProtocols(configuration.get("ssl.enabled.protocols", "TLSv1.2,TLSv1.3")).withTrustStoreFile(configuration.get("ssl.truststore.file", "")).withTrustStorePassword(configuration.get("ssl.truststore.password", "")).withSslVerify(configuration.get("ssl.verify", true)).withSslTimeout(configuration.get("ssl.timeout", 0)).build()).withTimeout(configuration.get("timeout", 0)).build();
   }

   public CredentialValue get(String group, String name, String credentialStoreOptions) throws StageException {
      try {
         return (CredentialValue)this.getCredentialCache().get(this.encode(group, name, credentialStoreOptions));
      } catch (ExecutionException var5) {
         if (var5.getCause() instanceof StageException) {
            throw (StageException)var5.getCause();
         } else {
            throw new StageException(Errors.THYCOTIC_01, new Object[]{this.getContext().getId(), name, var5});
         }
      }
   }

   public void destroy() {
      if (this.credentialCache != null) {
         this.credentialCache.cleanUp();
         this.credentialCache = null;
      }

   }

   @VisibleForTesting
   protected GetThycoticSecrets getSecret() {
      return this.secret;
   }

   @VisibleForTesting
   protected AuthRenewalTask getAuth() {
      return this.authRenewal;
   }

   @VisibleForTesting
   protected CloseableHttpClient getClient() {
      return this.httpclient;
   }

   @VisibleForTesting
   protected LoadingCache getCredentialCache() {
      return this.credentialCache;
   }

   @VisibleForTesting
   protected long getCredentialRefreshSeconds() {
      return this.credentialRefresh;
   }

   @VisibleForTesting
   protected long getCredentialRetrySeconds() {
      return this.credentialRetry;
   }

   @VisibleForTesting
   protected long getCacheExpirationSeconds() {
      return this.cacheExpirationSeconds;
   }

   @VisibleForTesting
   protected CredentialValue createCredentialValue(String encodedStr) {
      return new ThycoticCredentialValue(encodedStr);
   }

   protected String encode(String group, String name, String options) {
      return Joiner.on("\n").join(group, name, new Object[]{options});
   }

   public CredentialStore.Context getContext() {
      return this.context;
   }

   protected String[] decode(String str) {
      List splits = Splitter.on("\n").splitToList(str);
      Preconditions.checkArgument(splits.size() == 3, Utils.format("Store '{}' invalid value '{}'", new Object[]{str}));
      return (String[])splits.toArray(new String[3]);
   }

   @VisibleForTesting
   protected long now() {
      return System.currentTimeMillis();
   }

   static {
      CACHE_EXPIRATION_DEFAULT = TimeUnit.SECONDS.toSeconds(1800L);
      CREDENTIAL_REFRESH_DEFAULT = TimeUnit.SECONDS.toSeconds(30L);
      CREDENTIAL_RETRY_DEFAULT = TimeUnit.SECONDS.toSeconds(15L);
   }

   public class ThycoticCredentialValue implements CredentialValue {
      private final String group;
      private final String name;
      private final Map options;
      private volatile String secret;
      private volatile long lastFetch;
      private volatile long currentInterval;
      private long refreshSeconds;
      private long retrySeconds;
      private final Integer secretId;
      private final String secretField;

      private ThycoticCredentialValue(String encodedStr) {
         this.refreshSeconds = ThycoticCredentialStore.this.getCredentialRefreshSeconds();
         this.retrySeconds = ThycoticCredentialStore.this.getCredentialRetrySeconds();
         String[] params = ThycoticCredentialStore.this.decode(encodedStr);
         this.group = params[0];
         this.name = params[1];
         String[] splits = this.name.split(ThycoticCredentialStore.this.configuration.get("nameSeparator", "-"));
         Preconditions.checkArgument(splits.length == 2, Utils.format("Store '{}' invalid value '{}'", new Object[]{ThycoticCredentialStore.this.getContext().getId(), this.name}));
         this.secretId = Integer.valueOf(splits[0]);
         this.secretField = splits[1];
         this.options = Splitter.on(",").omitEmptyStrings().trimResults().withKeyValueSeparator("=").split(params[2]);
         if (this.options.containsKey("refresh")) {
            try {
               this.refreshSeconds = Long.parseLong((String)this.options.get("refresh"));
            } catch (Exception var7) {
               ThycoticCredentialStore.LOG.warn("Store '{}' credential '{}' invalid option '{}' value '{}'", new Object[]{ThycoticCredentialStore.this.getContext().getId(), this.name, "refresh", this.options.get("refresh")});
            }
         }

         if (this.options.containsKey("retry")) {
            try {
               this.retrySeconds = Long.parseLong((String)this.options.get("retry"));
            } catch (Exception var6) {
               ThycoticCredentialStore.LOG.warn("Store '{}' credential '{}' invalid option '{}' value '{}'", new Object[]{ThycoticCredentialStore.this.getContext().getId(), this.name, "retry", this.options.get("retry")});
            }
         }

      }

      @VisibleForTesting
      protected long getRefreshSeconds() {
         return this.refreshSeconds;
      }

      @VisibleForTesting
      protected long getRetrySeconds() {
         return this.retrySeconds;
      }

      public String get() throws StageException {
         long now = ThycoticCredentialStore.this.now();
         if (now - this.lastFetch > this.currentInterval) {
            ThycoticCredentialStore.LOG.debug("Store '{}' credential '{}' fetching value", ThycoticCredentialStore.this.getContext().getId(), this.name);
            String updatedSecret = ThycoticCredentialStore.this.getSecret().getSecretField(ThycoticCredentialStore.this.getClient(), ThycoticCredentialStore.this.getAuth().getAccessToken(), ThycoticCredentialStore.this.secretServerUrl, this.secretId, this.secretField, this.group);
            if (updatedSecret != null) {
               this.secret = updatedSecret;
               this.currentInterval = this.getRefreshSeconds() * 1000L;
            } else {
               if (this.secret == null) {
                  throw new StageException(Errors.THYCOTIC_01, new Object[]{this.name, ThycoticCredentialStore.this.credentialRetry});
               }

               ThycoticCredentialStore.LOG.debug("Store '{}' credential '{}' using cached value due to previous exception", ThycoticCredentialStore.this.getContext().getId(), this.name);
               this.currentInterval = this.getRetrySeconds() * 1000L;
            }

            this.lastFetch = ThycoticCredentialStore.this.now();
         } else {
            ThycoticCredentialStore.LOG.debug("Store '{}' credential '{}' using cached value", ThycoticCredentialStore.this.getContext().getId(), this.name);
         }

         return this.secret;
      }

      public String toString() {
         return "ThycoticCredentialValue{name='" + this.name + '\'' + ", options=" + this.options + '}';
      }

      // $FF: synthetic method
      ThycoticCredentialValue(String x1, Object x2) {
         this(x1);
      }
   }
}
