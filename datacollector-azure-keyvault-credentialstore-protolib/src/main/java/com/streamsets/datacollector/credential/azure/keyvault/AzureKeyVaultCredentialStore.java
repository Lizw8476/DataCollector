package com.streamsets.datacollector.credential.azure.keyvault;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Preconditions;
import com.google.common.base.Splitter;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.microsoft.aad.adal4j.AuthenticationException;
import com.microsoft.azure.AzureEnvironment;
import com.microsoft.azure.credentials.MSICredentials;
import com.microsoft.azure.keyvault.KeyVaultClient;
import com.microsoft.azure.keyvault.models.CertificateBundle;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.credential.CredentialStore;
import com.streamsets.pipeline.api.credential.CredentialStoreDef;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@CredentialStoreDef(
   label = "Azure Key Vault"
)
public class AzureKeyVaultCredentialStore implements CredentialStore {
   private static final Logger LOG = LoggerFactory.getLogger(AzureKeyVaultCredentialStore.class);
   @VisibleForTesting
   protected static final String DELIMITER_FOR_CACHE_KEY = "\n";
   private static final String VAULT_CLIENT_ID = "client.id";
   private static final String VAULT_CLIENT_KEY = "client.key";
   private static final String VAULT_URL = "vault.url";
   private static final String VAULT_SECURITY_METHOD = "credential.method";
   private static final String OPTION_URL = "url";
   private static final String REFRESH_OPTION = "refresh";
   private static final String RETRY_OPTION = "retry";
   private static final String CREDENTIAL_TYPE = "credentialType";
   private static final String CERTIFICATE = "certificate";
   public static final String CACHE_EXPIRATION_PROP = "cache.inactivityExpiration.millis";
   public static final long CACHE_EXPIRATION_DEFAULT;
   public static final String CREDENTIAL_REFRESH_PROP = "credential.refresh.millis";
   public static final long CREDENTIAL_REFRESH_DEFAULT;
   public static final String CREDENTIAL_RETRY_PROP = "credential.retry.millis";
   public static final long CREDENTIAL_RETRY_DEFAULT;
   private static final String BEGIN_CERT = "-----BEGIN CERTIFICATE-----";
   private static final String END_CERT = "-----END CERTIFICATE-----";
   private static final String AZURE_VAULT_OBJECT_NAME_PATTERN = "^([a-zA-Z])([a-zA-Z0-9-]{0,126})$";
   private static final String AZURE_AUTH_METHOD_CLIENT_KEYS = "clientKeys";
   private static final String AZURE_AUTH_METHOD_MANAGED_IDENTITY = "managedIdentity";
   private CredentialStore.Context context;
   private String clientID;
   private String clientKey;
   private String vaultUrl;
   private String securityMethod;
   private LoadingCache cache;
   private long expirationMillis;
   private long credentialRefresh;
   private long credentialRetry;
   private KeyVaultClient client;

   public List init(CredentialStore.Context context) {
      List issues = new ArrayList();
      this.context = context;
      this.clientID = context.getConfig("client.id");
      this.clientKey = context.getConfig("client.key");
      this.vaultUrl = context.getConfig("vault.url");
      this.securityMethod = context.getConfig("credential.method");
      if (this.securityMethod.equals("clientKeys")) {
         if (this.clientID == null || this.clientID.isEmpty()) {
            issues.add(context.createConfigIssue(Errors.KEY_VAULT_CRED_STORE_11, new Object[]{"client.id"}));
         }

         if (this.clientKey == null || this.clientKey.isEmpty()) {
            issues.add(context.createConfigIssue(Errors.KEY_VAULT_CRED_STORE_11, new Object[]{"client.key"}));
         }
      } else if (!this.securityMethod.equals("managedIdentity")) {
         issues.add(context.createConfigIssue(Errors.KEY_VAULT_CRED_STORE_12, new Object[]{this.securityMethod}));
      }

      if (this.vaultUrl == null || this.vaultUrl.isEmpty()) {
         issues.add(context.createConfigIssue(Errors.KEY_VAULT_CRED_STORE_00, new Object[]{"vault.url"}));
      }

      if (issues.isEmpty()) {
         try {
            this.client = this.createClient();
            LOG.debug("Starting Key Vault credential store... URL: '{}'", this.vaultUrl);
         } catch (Exception var6) {
            issues.add(context.createConfigIssue(Errors.KEY_VAULT_CRED_STORE_03, new Object[]{var6.getMessage()}));
            return issues;
         }

         Configuration configuration = this.getConfiguration();
         this.expirationMillis = configuration.get("cache.inactivityExpiration.millis", CACHE_EXPIRATION_DEFAULT);

         try {
            this.getAzureClient().getSecret(this.vaultUrl, "test-AzureKeyVaultCredentialStore");
         } catch (AuthenticationException var5) {
            issues.add(context.createConfigIssue(Errors.KEY_VAULT_CRED_STORE_04, new Object[]{var5.getMessage()}));
            return issues;
         }

         this.cache = CacheBuilder.newBuilder().expireAfterAccess(this.getCacheExpirationMillis(), TimeUnit.MILLISECONDS).build(new CacheLoader() {
            public CredentialValue load(String key) throws Exception {
               return AzureKeyVaultCredentialStore.this.createCredentialValue(key);
            }
         });
         this.credentialRefresh = configuration.get("credential.refresh.millis", CREDENTIAL_REFRESH_DEFAULT);
         this.credentialRetry = configuration.get("credential.retry.millis", CREDENTIAL_RETRY_DEFAULT);
         LOG.debug("Store '{}' credential refresh '{}'ms, retry '{}'ms", new Object[]{context.getId(), this.getCredentialRefreshMillis(), this.getCredentialRetryMillis()});
      }

      return issues;
   }

   @VisibleForTesting
   protected Configuration getConfiguration() {
      return new Configuration(this.context);
   }

   @VisibleForTesting
   protected KeyVaultClient createClient() {
      KeyVaultClient keyVaultClient = null;
      if (this.securityMethod.equals("clientKeys")) {
         AzureKeyVaultClientFactory azureKeyVaultClientFactory = new AzureKeyVaultClientFactoryImpl();
         keyVaultClient = new KeyVaultClient(azureKeyVaultClientFactory.create(this.clientID, this.clientKey));
      } else if (this.securityMethod.equals("managedIdentity")) {
         MSICredentials credentials = new MSICredentials(AzureEnvironment.AZURE);
         keyVaultClient = new KeyVaultClient(credentials);
      }

      return keyVaultClient;
   }

   public CredentialValue get(String group, String name, String options) throws StageException {
      try {
         Errors retErrorCode = this.validateCredential(name, this.vaultUrl);
         if (retErrorCode != null) {
            throw new StageException(retErrorCode, new Object[]{name, this.vaultUrl});
         } else {
            return (CredentialValue)this.getCache().get(this.encode(group, name, options));
         }
      } catch (ExecutionException var5) {
         if (var5.getCause() instanceof StageException) {
            throw (StageException)var5.getCause();
         } else {
            throw new StageException(Errors.KEY_VAULT_CRED_STORE_02, new Object[]{this.getContext().getId(), name, var5});
         }
      }
   }

   private Errors validateCredential(String secretName, String vaultUrl) {
      try {
         if (!secretName.matches("^([a-zA-Z])([a-zA-Z0-9-]{0,126})$")) {
            return Errors.KEY_VAULT_CRED_STORE_10;
         } else if (this.getAzureClient() == null) {
            return Errors.KEY_VAULT_CRED_STORE_05;
         } else if (this.getAzureClient().getSecret(vaultUrl, secretName) == null) {
            return Errors.KEY_VAULT_CRED_STORE_06;
         } else if (this.getAzureClient().getSecret(vaultUrl, secretName).value() == null) {
            return Errors.KEY_VAULT_CRED_STORE_07;
         } else {
            return this.getAzureClient().getSecret(vaultUrl, secretName).value().isEmpty() ? Errors.KEY_VAULT_CRED_STORE_08 : null;
         }
      } catch (Exception var4) {
         throw new StageException(Errors.KEY_VAULT_CRED_STORE_09, new Object[]{vaultUrl, secretName, var4});
      }
   }

   public void destroy() {
      if (this.cache != null) {
         this.cache.cleanUp();
         this.cache = null;
      }

      if (this.client != null) {
         this.client = null;
      }

   }

   @VisibleForTesting
   protected LoadingCache getCache() {
      return this.cache;
   }

   @VisibleForTesting
   protected CredentialValue createCredentialValue(String encodedStr) {
      return new AzureKeyVaultCredentialValue(encodedStr);
   }

   @VisibleForTesting
   protected long getCredentialRefreshMillis() {
      return this.credentialRefresh;
   }

   @VisibleForTesting
   protected long getCredentialRetryMillis() {
      return this.credentialRetry;
   }

   @VisibleForTesting
   protected long getCacheExpirationMillis() {
      return this.expirationMillis;
   }

   @VisibleForTesting
   protected String getURL() {
      return this.vaultUrl;
   }

   public CredentialStore.Context getContext() {
      return this.context;
   }

   @VisibleForTesting
   protected KeyVaultClient getAzureClient() {
      return this.client;
   }

   protected String encode(String group, String name, String options) {
      return group + "\n" + name + "\n" + options;
   }

   protected String[] decode(String str) {
      List splits = Splitter.on("\n").splitToList(str);
      Preconditions.checkArgument(splits.size() == 3, Utils.format("Store '{}' invalid value '{}'", new Object[]{this.getContext().getId(), str}));
      return (String[])splits.toArray(new String[3]);
   }

   @VisibleForTesting
   protected long now() {
      return System.currentTimeMillis();
   }

   static {
      CACHE_EXPIRATION_DEFAULT = TimeUnit.MINUTES.toMillis(30L);
      CREDENTIAL_REFRESH_DEFAULT = TimeUnit.SECONDS.toMillis(30L);
      CREDENTIAL_RETRY_DEFAULT = TimeUnit.SECONDS.toMillis(15L);
   }

   public class AzureKeyVaultCredentialValue implements CredentialValue {
      private final String group;
      private final String name;
      private final Map options;
      private volatile long lastFetch;
      private volatile long currentInterval;
      private volatile String value;
      private boolean throwException;
      private long refreshMillis;
      private long retryMillis;

      @VisibleForTesting
      protected String getGroup() {
         return this.group;
      }

      @VisibleForTesting
      protected String getName() {
         return this.name;
      }

      @VisibleForTesting
      protected Map getOptions() {
         return this.options;
      }

      private AzureKeyVaultCredentialValue(String encodedStr) {
         this.refreshMillis = AzureKeyVaultCredentialStore.this.getCredentialRefreshMillis();
         this.retryMillis = AzureKeyVaultCredentialStore.this.getCredentialRetryMillis();
         String[] params = AzureKeyVaultCredentialStore.this.decode(encodedStr);
         this.group = params[0];
         this.name = params[1];
         this.options = Splitter.on(",").omitEmptyStrings().trimResults().withKeyValueSeparator("=").split(params[2]);
         AzureKeyVaultCredentialStore.LOG.debug("Get key for: '{}' and options: '{}'", this.name, this.options.toString());
         if (this.options.containsKey("url")) {
            try {
               AzureKeyVaultCredentialStore.this.vaultUrl = (String)this.options.get("url");
            } catch (Exception var7) {
               AzureKeyVaultCredentialStore.LOG.warn("Store '{}' credential '{}' invalid option '{}' value '{}'", new Object[]{AzureKeyVaultCredentialStore.this.getContext().getId(), this.name, "url", this.options.get("url")});
            }
         }

         if (this.options.containsKey("refresh")) {
            try {
               this.refreshMillis = Long.parseLong((String)this.options.get("refresh"));
            } catch (Exception var6) {
               AzureKeyVaultCredentialStore.LOG.warn("Store '{}' credential '{}' invalid option '{}' value '{}'", new Object[]{AzureKeyVaultCredentialStore.this.getContext().getId(), this.name, "refresh", this.options.get("refresh")});
            }
         }

         if (this.options.containsKey("retry")) {
            try {
               this.retryMillis = Long.parseLong((String)this.options.get("retry"));
            } catch (Exception var5) {
               AzureKeyVaultCredentialStore.LOG.warn("Store '{}' credential '{}' invalid option '{}' value '{}'", new Object[]{AzureKeyVaultCredentialStore.this.getContext().getId(), this.name, "retry", this.options.get("retry")});
            }
         }

         AzureKeyVaultCredentialStore.LOG.debug("Store '{}' credential updated refresh '{}'ms, retry '{}'ms, url '{}'", new Object[]{AzureKeyVaultCredentialStore.this.context.getId(), AzureKeyVaultCredentialStore.this.getCredentialRefreshMillis(), AzureKeyVaultCredentialStore.this.getCredentialRetryMillis(), AzureKeyVaultCredentialStore.this.getURL()});
         this.currentInterval = AzureKeyVaultCredentialStore.this.getCredentialRefreshMillis();
      }

      @VisibleForTesting
      protected long getRefreshMillis() {
         return this.refreshMillis;
      }

      @VisibleForTesting
      protected long getRetryMillis() {
         return this.retryMillis;
      }

      public String get() throws StageException {
         long now = AzureKeyVaultCredentialStore.this.now();
         if (now - this.lastFetch > this.currentInterval) {
            try {
               AzureKeyVaultCredentialStore.LOG.debug("Store '{}' credential '{}' fetching value", AzureKeyVaultCredentialStore.this.getContext().getId(), this.name);
               if (this.options.containsKey("credentialType") && ((String)this.options.get("credentialType")).equals("certificate")) {
                  CertificateBundle certificate = AzureKeyVaultCredentialStore.this.getAzureClient().getCertificate(AzureKeyVaultCredentialStore.this.vaultUrl, this.name);
                  this.value = "-----BEGIN CERTIFICATE-----" + new String(Base64.getEncoder().encode(certificate.cer())) + "-----END CERTIFICATE-----";
               } else {
                  this.value = AzureKeyVaultCredentialStore.this.getAzureClient().getSecret(AzureKeyVaultCredentialStore.this.vaultUrl, this.name).value();
               }

               this.lastFetch = AzureKeyVaultCredentialStore.this.now();
               this.currentInterval = this.getRefreshMillis();
               this.throwException = false;
            } catch (Exception var4) {
               AzureKeyVaultCredentialStore.LOG.warn("Store '{}' credential '{}' error fetching value: ", new Object[]{AzureKeyVaultCredentialStore.this.getContext().getId(), this.name, var4});
               this.lastFetch = AzureKeyVaultCredentialStore.this.now();
               this.currentInterval = this.getRetryMillis();
               this.throwException = true;
               throw var4;
            }
         } else {
            if (this.throwException) {
               throw new StageException(Errors.KEY_VAULT_CRED_STORE_01, new Object[]{AzureKeyVaultCredentialStore.this.getContext().getId(), this.name, AzureKeyVaultCredentialStore.this.credentialRetry});
            }

            AzureKeyVaultCredentialStore.LOG.debug("Store '{}' credential '{}' using cached value", AzureKeyVaultCredentialStore.this.getContext().getId(), this.name);
         }

         return this.value;
      }

      public String toString() {
         return "AzureKeyVaultCredentialStore{name='" + this.name + '\'' + ", options=" + this.options + '}';
      }

      // $FF: synthetic method
      AzureKeyVaultCredentialValue(String x1, Object x2) {
         this(x1);
      }
   }
}
