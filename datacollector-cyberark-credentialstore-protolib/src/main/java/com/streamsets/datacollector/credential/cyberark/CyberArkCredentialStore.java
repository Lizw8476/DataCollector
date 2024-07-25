package com.streamsets.datacollector.credential.cyberark;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Preconditions;
import com.google.common.base.Splitter;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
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
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@CredentialStoreDef(
   label = "CyberArk KeyStore"
)
public class CyberArkCredentialStore implements CredentialStore {
   private static final Logger LOG = LoggerFactory.getLogger(CyberArkCredentialStore.class);
   public static final String CACHE_EXPIRATION_PROP = "cache.inactivityExpiration.millis";
   public static final long CACHE_EXPIRATION_DEFAULT;
   public static final String CYBERARK_CONNECTOR_PROP = "connector";
   public static final String CYBERARK_CONNECTOR_LOCAL = "local";
   public static final String CYBERARK_CONNECTOR_WEB_SERVICES = "webservices";
   public static final String CYBERARK_CONNECTOR_DEFAULT = "webservices";
   public static final String CREDENTIAL_REFRESH_PROP = "credential.refresh.millis";
   public static final long CREDENTIAL_REFRESH_DEFAULT;
   public static final String CREDENTIAL_RETRY_PROP = "credential.retry.millis";
   public static final long CREDENTIAL_RETRY_DEFAULT;
   public static final String REFRESH_OPTION = "refresh";
   public static final String RETRY_OPTION = "retry";
   private CredentialStore.Context context;
   private Fetcher fetcher;
   private LoadingCache cache;
   private long expirationMillis;
   private long credentialRefresh;
   private long credentialRetry;
   @VisibleForTesting
   protected static final String DELIMITER_FOR_CACHE_KEY = "\n";

   public List init(CredentialStore.Context context) {
      this.context = context;
      List issues = new ArrayList();
      Configuration configuration = new Configuration(context);
      this.expirationMillis = configuration.get("cache.inactivityExpiration.millis", CACHE_EXPIRATION_DEFAULT);

      try {
         this.fetcher = this.createFetcher(configuration);
         LOG.debug("Using '{}'", this.fetcher.getClass().getSimpleName());
         this.fetcher.init(configuration);
      } catch (Exception var5) {
         issues.add(context.createConfigIssue(Errors.CYBERARCK_000, new Object[]{context.getId(), var5}));
      }

      if (issues.isEmpty()) {
         this.cache = CacheBuilder.newBuilder().expireAfterAccess(this.getCacheExpirationMillis(), TimeUnit.MILLISECONDS).build(new CacheLoader() {
            public CredentialValue load(String key) throws Exception {
               return CyberArkCredentialStore.this.createCredentialValue(key);
            }
         });
         this.credentialRefresh = configuration.get("credential.refresh.millis", CREDENTIAL_REFRESH_DEFAULT);
         this.credentialRetry = configuration.get("credential.retry.millis", CREDENTIAL_RETRY_DEFAULT);
         LOG.debug("Store '{}' credential refresh '{}'ms, retry '{}'ms", new Object[]{context.getId(), this.getCredentialRefreshMillis(), this.getCredentialRetryMillis()});
      }

      return issues;
   }

   @VisibleForTesting
   protected Fetcher createFetcher(Configuration configuration) {
      Object fetcher;
      switch (configuration.get("connector", "webservices")) {
         case "webservices":
            fetcher = new WebServicesFetcher();
            break;
         case "local":
            fetcher = new LocalFetcher();
            break;
         default:
            throw new RuntimeException(Utils.format("Store '{}' invalid fetcher type '{}'", new Object[]{this.getContext().getId(), fetcherType}));
      }

      return (Fetcher)fetcher;
   }

   public CredentialValue get(String group, String name, String options) throws StageException {
      try {
         return (CredentialValue)this.getCache().get(this.encode(group, name, options));
      } catch (ExecutionException var5) {
         if (var5.getCause() instanceof StageException) {
            throw (StageException)var5.getCause();
         } else {
            throw new StageException(Errors.CYBERARCK_001, new Object[]{this.getContext().getId(), name, var5});
         }
      }
   }

   public void destroy() {
      if (this.cache != null) {
         this.cache.cleanUp();
         this.cache = null;
      }

      if (this.fetcher != null) {
         this.fetcher.destroy();
         this.fetcher = null;
      }

   }

   @VisibleForTesting
   protected LoadingCache getCache() {
      return this.cache;
   }

   @VisibleForTesting
   protected Fetcher getFetcher() {
      return this.fetcher;
   }

   @VisibleForTesting
   protected long getCacheExpirationMillis() {
      return this.expirationMillis;
   }

   @VisibleForTesting
   protected long getCredentialRefreshMillis() {
      return this.credentialRefresh;
   }

   @VisibleForTesting
   protected long getCredentialRetryMillis() {
      return this.credentialRetry;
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
   protected CredentialValue createCredentialValue(String encodedStr) {
      return new CyberArkCredentialValue(encodedStr);
   }

   public CredentialStore.Context getContext() {
      return this.context;
   }

   public String getGroupsSecretName(String name) {
      String separator = ((WebServicesFetcher)this.fetcher).getSeparator();
      String[] splitName = name.split(Pattern.quote(separator));
      String groupName = name;
      if (splitName.length == 4) {
         groupName = name.substring(0, name.length() - separator.length() - splitName[3].length());
      } else if (splitName.length != 3) {
         throw new StageException(Errors.CYBERARCK_005, new Object[]{name});
      }

      return groupName + "-groups";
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

   class CyberArkCredentialValue implements CredentialValue {
      private final String group;
      private final String name;
      private final Map options;
      private volatile long lastFetch;
      private volatile long currentInterval;
      private volatile String value;
      private long refreshMillis;
      private long retryMillis;
      private boolean throwException;

      private CyberArkCredentialValue(String encodedStr) {
         this.refreshMillis = CyberArkCredentialStore.this.getCredentialRefreshMillis();
         this.retryMillis = CyberArkCredentialStore.this.getCredentialRetryMillis();
         String[] params = CyberArkCredentialStore.this.decode(encodedStr);
         this.group = params[0];
         this.name = params[1];
         this.options = Splitter.on(",").omitEmptyStrings().trimResults().withKeyValueSeparator("=").split(params[2]);
         if (this.options.containsKey("refresh")) {
            try {
               this.refreshMillis = Long.parseLong((String)this.options.get("refresh"));
            } catch (Exception var6) {
               CyberArkCredentialStore.LOG.warn("Store '{}' credential '{}' invalid option '{}' value '{}'", new Object[]{CyberArkCredentialStore.this.getContext().getId(), this.name, "refresh", this.options.get("refresh")});
            }
         }

         if (this.options.containsKey("retry")) {
            try {
               this.retryMillis = Long.parseLong((String)this.options.get("retry"));
            } catch (Exception var5) {
               CyberArkCredentialStore.LOG.warn("Store '{}' credential '{}' invalid option '{}' value '{}'", new Object[]{CyberArkCredentialStore.this.getContext().getId(), this.name, "retry", this.options.get("retry")});
            }
         }

         this.currentInterval = CyberArkCredentialStore.this.getCredentialRefreshMillis();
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
         long now = CyberArkCredentialStore.this.now();
         if (now - this.lastFetch > this.currentInterval) {
            try {
               CyberArkCredentialStore.LOG.debug("Store '{}' credential '{}' fetching value", CyberArkCredentialStore.this.getContext().getId(), this.name);
               this.value = CyberArkCredentialStore.this.getFetcher().fetch(this.group, this.name, this.options);
               this.lastFetch = CyberArkCredentialStore.this.now();
               this.currentInterval = this.getRefreshMillis();
               this.throwException = false;
            } catch (Exception var4) {
               CyberArkCredentialStore.LOG.warn("Store '{}' credential '{}' error fetching value: ", new Object[]{CyberArkCredentialStore.this.getContext().getId(), this.name, var4});
               this.lastFetch = CyberArkCredentialStore.this.now();
               this.currentInterval = this.getRetryMillis();
               this.throwException = true;
               throw var4;
            }
         } else {
            if (this.throwException) {
               throw new StageException(Errors.CYBERARCK_002, new Object[]{CyberArkCredentialStore.this.getContext().getId(), this.name, CyberArkCredentialStore.this.credentialRetry});
            }

            CyberArkCredentialStore.LOG.debug("Store '{}' credential '{}' using cached value", CyberArkCredentialStore.this.getContext().getId(), this.name);
         }

         return this.value;
      }

      public String toString() {
         return "CyberArkCredentialValue{name='" + this.name + '\'' + ", options=" + this.options + '}';
      }

      // $FF: synthetic method
      CyberArkCredentialValue(String x1, Object x2) {
         this(x1);
      }
   }
}
