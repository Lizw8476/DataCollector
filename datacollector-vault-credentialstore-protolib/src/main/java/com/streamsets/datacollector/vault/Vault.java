package com.streamsets.datacollector.vault;

import com.google.common.base.Splitter;
import com.google.common.hash.HashFunction;
import com.google.common.hash.Hasher;
import com.google.common.hash.Hashing;
import com.streamsets.datacollector.vault.api.VaultException;
import com.streamsets.pipeline.api.credential.CredentialStore;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.IOException;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Vault {
   private static final Logger LOG = LoggerFactory.getLogger(Vault.class);
   private static final HashFunction HASH_FUNCTION = Hashing.sha256();
   private static final ScheduledExecutorService EXECUTOR = Executors.newSingleThreadScheduledExecutor();
   private static final String VAULT_ADDR = "addr";
   private static final Splitter mapSplitter = Splitter.on('/').trimResults().omitEmptyStrings();
   private final ConcurrentMap secrets = new ConcurrentHashMap();
   private final ConcurrentMap leases = new ConcurrentHashMap();
   private CredentialStore.Context context;
   private String csId;
   private String roleId;
   private String namespace;
   private AuthBackend authBackend;
   private VaultConfiguration config;
   private long leaseExpirationBuffer;
   private long renewalInterval;
   private volatile long authExpirationTime;
   private Configuration configuration;
   private ScheduledFuture scheduledFuture;

   public Vault(CredentialStore.Context context) {
      this.context = context;
   }

   public void init() {
      this.csId = this.context.getId();
      this.configuration = new Configuration(this.context);
      if (this.configuration.get("addr", "").isEmpty()) {
         throw new VaultRuntimeException("Vault address not set");
      } else {
         this.config = this.parseVaultConfigs(this.configuration);
         this.config = this.getConfig();
         LOG.debug("CredentialStore '{}' Vault, scheduling renewal every '{}' seconds", this.csId, this.renewalInterval);
         this.scheduledFuture = EXECUTOR.scheduleWithFixedDelay(new VaultRenewalTask(this.leases, this.secrets), this.renewalInterval, this.renewalInterval, TimeUnit.SECONDS);
      }
   }

   public void destroy() {
      LOG.debug("CredentialStore '{}' Vault, canceling renewal", this.csId);
      this.scheduledFuture.cancel(true);
   }

   static String calculateUserId(String csId) {
      try {
         InetAddress ip = InetAddress.getLocalHost();
         NetworkInterface netIf = NetworkInterface.getByInetAddress(ip);
         byte[] mac = netIf.getHardwareAddress();
         if (mac == null) {
            for(Enumeration netIfs = NetworkInterface.getNetworkInterfaces(); netIfs.hasMoreElements() && mac == null; mac = netIf.getHardwareAddress()) {
               netIf = (NetworkInterface)netIfs.nextElement();
            }
         }

         if (mac == null) {
            throw new IllegalStateException("Could not find network interface with MAC address.");
         } else {
            Hasher hasher = HASH_FUNCTION.newHasher(6);
            return hasher.putBytes(mac).hash().toString();
         }
      } catch (IOException var5) {
         LOG.error("CredentialStore '{}' Vault, could not compute Vault user-id: ", csId, var5);
         throw new VaultRuntimeException("Could not compute Vault user-id: " + var5.toString());
      }
   }

   public String token() {
      return this.getConfig().getToken();
   }

   public String read(String path, String key) {
      return this.read(path, key, 0L);
   }

   public String read(String path, String key, long delay) {
      return this.read(path, key, delay, this.getConfig().getVersion());
   }

   public String read(String path, String key, long delay, int version) {
      String leaseId;
      if (version == 2) {
         boolean isData = false;
         Iterator var7 = mapSplitter.split(path).iterator();

         while(var7.hasNext()) {
            leaseId = (String)var7.next();
            if (isData) {
               path = path.concat("/").concat(leaseId);
            } else {
               path = leaseId.concat("/data");
               isData = true;
            }
         }
      } else if (version != 1) {
         throw new VaultRuntimeException(Utils.format("Version not allowed: {}", new Object[]{version}));
      }

      path = this.namespace.concat(path);
      if (!this.secrets.containsKey(path)) {
         VaultClient vault = new VaultClient(this.getConfig());

         Secret secret;
         try {
            secret = vault.logical().read(path);
         } catch (VaultException var11) {
            LOG.error(var11.toString(), var11);
            throw new VaultRuntimeException(var11.toString());
         }

         if (secret.isRenewable()) {
            leaseId = secret.getLeaseId();
         } else {
            leaseId = path + "/";
         }

         this.leases.put(leaseId, System.currentTimeMillis() + (long)(secret.getLeaseDuration() * 1000));
         this.secrets.put(path, secret);

         try {
            Thread.sleep(delay);
         } catch (InterruptedException var10) {
            Thread.currentThread().interrupt();
         }
      }

      Map data = ((Secret)this.secrets.get(path)).getData();
      if (version == 2) {
         data = (Map)data.get("data");
      }

      String value = (String)this.getSecretValue(data, key).orElseThrow(() -> {
         return new VaultRuntimeException("Value not found for key");
      });
      LOG.trace("CredentialStore '{}' Vault, retrieved value for key '{}'", this.csId, key);
      return value;
   }

   private Optional getSecretValue(Object base, String key) {
      if (base instanceof Map) {
         Object data = ((Map)base).get(key);
         return !(data instanceof String) ? Optional.empty() : Optional.of(data.toString());
      } else {
         throw new IllegalStateException(Utils.format("Unsupported data element type '{}'", new Object[]{base.getClass().getName()}));
      }
   }

   private VaultConfiguration getConfig() {
      if (this.config == null) {
         throw new VaultRuntimeException("Vault has not been configured for this Data Collector.");
      } else {
         if (this.authExpirationTime != Long.MAX_VALUE && this.authExpirationTime - System.currentTimeMillis() <= 1000L) {
            VaultClient vault = new VaultClient(this.config);

            Secret auth;
            try {
               if (this.authBackend == Vault.AuthBackend.APP_ID) {
                  auth = vault.authenticate().appId(this.roleId, calculateUserId(this.csId));
               } else {
                  auth = vault.authenticate().appRole(this.roleId, this.getSecretId(), this.namespace);
               }
            } catch (VaultException var5) {
               LOG.error(var5.toString(), var5);
               throw new VaultRuntimeException(var5.toString());
            }

            long leaseDuration = (long)auth.getAuth().getLeaseDuration();
            if (leaseDuration > 0L) {
               this.authExpirationTime = System.currentTimeMillis() + leaseDuration * 1000L;
            } else {
               this.authExpirationTime = Long.MAX_VALUE;
            }

            this.config = VaultConfigurationBuilder.newVaultConfiguration().fromVaultConfiguration(this.config).withToken(auth.getAuth().getClientToken()).build();
         }

         return this.config;
      }
   }

   private String getSecretId() {
      return this.configuration.get("secret.id", "");
   }

   private VaultConfiguration parseVaultConfigs(Configuration configuration) {
      this.leaseExpirationBuffer = (long)configuration.get("lease.expiration.buffer.sec", 120);
      this.renewalInterval = (long)configuration.get("lease.renewal.interval.sec", 60);
      this.namespace = configuration.get("namespace", "");
      if (configuration.hasName("role.id")) {
         this.authBackend = Vault.AuthBackend.APP_ROLE;
         this.roleId = configuration.get("role.id", "");
         if (configuration.get("secret.id", "").isEmpty()) {
            throw new VaultRuntimeException("secret.id must be specified when using AppRole auth.");
         }
      } else {
         this.authBackend = Vault.AuthBackend.APP_ID;
         this.roleId = configuration.get("app.id", "");
         LOG.debug("CredentialStore '{}' Vault, the App ID authentication mode is deprecated, please migrate to AppRole", this.csId);
         if (!this.namespace.isEmpty()) {
            LOG.error("Vault namespaces are not supported for App ID authentication mode");
         }
      }

      if (this.roleId.isEmpty()) {
         throw new VaultRuntimeException("role.id OR vault.app.id must be specified");
      } else {
         this.config = VaultConfigurationBuilder.newVaultConfiguration().withVersion(configuration.get("version", 1)).withAddress(configuration.get("addr", "http://localhost:8200")).withOpenTimeout(configuration.get("open.timeout", 0)).withProxyOptions(ProxyOptionsBuilder.newProxyOptions().withProxyAddress(configuration.get("proxy.address", "")).withProxyPort(configuration.get("proxy.port", 8080)).withProxyUsername(configuration.get("proxy.username", "")).withProxyPassword(configuration.get("proxy.password", "")).build()).withReadTimeout(configuration.get("read.timeout", 0)).withSslOptions(SslOptionsBuilder.newSslOptions().withEnabledProtocols(configuration.get("  ", "TLSv1.2,TLSv1.3")).withTrustStoreFile(configuration.get("ssl.truststore.file", "")).withTrustStorePassword(configuration.get("ssl.truststore.password", "")).withSslVerify(configuration.get("ssl.verify", true)).withSslTimeout(configuration.get("ssl.timeout", 0)).build()).withTimeout(configuration.get("timeout", 0)).build();
         return this.config;
      }
   }

   private static class Configuration {
      private final CredentialStore.Context context;

      public Configuration(CredentialStore.Context context) {
         this.context = context;
      }

      public boolean hasName(String name) {
         return this.context.getConfig(name) != null;
      }

      public String get(String name, String defaultValue) {
         String value = this.context.getConfig(name);
         return value != null ? value : defaultValue;
      }

      public long get(String name, long defaultValue) {
         String value = this.context.getConfig(name);
         return value != null ? Long.parseLong(value) : defaultValue;
      }

      public int get(String name, int defaultValue) {
         String value = this.context.getConfig(name);
         return value != null ? Integer.parseInt(value) : defaultValue;
      }

      public boolean get(String name, boolean defaultValue) {
         String value = this.context.getConfig(name);
         return value != null ? Boolean.parseBoolean(value) : defaultValue;
      }
   }

   private class VaultRenewalTask implements Runnable {
      private final ConcurrentMap leases;
      private final ConcurrentMap secrets;

      VaultRenewalTask(ConcurrentMap leases, ConcurrentMap secrets) {
         this.leases = leases;
         this.secrets = secrets;
      }

      public void run() {
         try {
            this.renewAuthToken();
            this.purgeExpiredLeases();
            this.purgeFailedRenewals(this.renewLeases());
         } catch (Throwable var2) {
            Vault.LOG.error("CredentialStore '{}' Vault, error in lease renewer: ", Vault.this.csId, var2);
         }

         Vault.LOG.debug("CredentialStore '{}' Vault, completed lease renewal.", Vault.this.csId);
      }

      private void renewAuthToken() {
         if (Vault.this.authExpirationTime != Long.MAX_VALUE && Vault.this.authExpirationTime - System.currentTimeMillis() <= Vault.this.leaseExpirationBuffer) {
            VaultClient vault = new VaultClient(Vault.this.config);

            try {
               Secret token = vault.authenticate().renewSelf();
               long leaseDuration = (long)token.getAuth().getLeaseDuration();
               Vault.LOG.debug("CredentialStore '{}' Vault, successfully renewed auth token by '{}'", Vault.this.csId, leaseDuration);
               if (leaseDuration > 0L) {
                  Vault.this.authExpirationTime = System.currentTimeMillis() + leaseDuration * 1000L;
               } else {
                  Vault.this.authExpirationTime = Long.MAX_VALUE;
               }
            } catch (VaultException var8) {
               Vault.LOG.error("CredentialStore '{}' Vault, Failed to renew auth token", Vault.this.csId, var8);
            } finally {
               Vault.this.authExpirationTime = 0L;
            }

         }
      }

      private void purgeFailedRenewals(List failedRenewalLeases) {
         Iterator var2 = failedRenewalLeases.iterator();

         while(var2.hasNext()) {
            String lease = (String)var2.next();
            Vault.LOG.debug("CredentialStore '{}' Vault, removing lease '{}' as expired.", Vault.this.csId, lease);
            this.leases.remove(lease);
            this.secrets.remove(this.getPath(lease));
         }

      }

      private List renewLeases() {
         List failedRenewalLeases = new ArrayList();
         Iterator var2 = this.leases.entrySet().iterator();

         while(var2.hasNext()) {
            Map.Entry lease = (Map.Entry)var2.next();
            Vault.LOG.debug("CredentialStore '{}' Vault, attempting renewal for leaseId '{}'", Vault.this.csId, lease.getKey());
            if (!this.renewLease(this.secrets, (String)lease.getKey())) {
               failedRenewalLeases.add((String)lease.getKey());
            }
         }

         return failedRenewalLeases;
      }

      private boolean renewLease(Map secrets, String leaseId) {
         VaultClient vault = new VaultClient(Vault.this.config);

         try {
            Secret renewal = vault.sys().lease().renew(leaseId);
            Vault.LOG.debug("CredentialStore '{}' Vault, renewed lease '{}' for '{}' seconds", new Object[]{Vault.this.csId, renewal.getLeaseId(), renewal.getLeaseDuration()});
            this.leases.put(renewal.getLeaseId(), System.currentTimeMillis() + (long)(renewal.getLeaseDuration() * 1000));
            return true;
         } catch (RuntimeException | VaultException var5) {
            Vault.LOG.error("CredentialStore '{}' Vault, failed to renew lease for '{}': ", new Object[]{Vault.this.csId, leaseId, var5});
            secrets.remove(this.getPath(leaseId));
            return false;
         }
      }

      private void purgeExpiredLeases() {
         List expiredLeases = new ArrayList(this.leases.size());
         Iterator var2 = this.leases.entrySet().iterator();

         while(var2.hasNext()) {
            Map.Entry lease = (Map.Entry)var2.next();
            if ((Long)lease.getValue() - System.currentTimeMillis() <= Vault.this.leaseExpirationBuffer) {
               expiredLeases.add((String)lease.getKey());
               this.secrets.remove(this.getPath((String)lease.getKey()));
            }
         }

         var2 = expiredLeases.iterator();

         while(var2.hasNext()) {
            String leasex = (String)var2.next();
            this.leases.remove(leasex);
            Vault.LOG.debug("CredentialStore Vault, removing lease '{}' as expired", leasex);
         }

      }

      private String getPath(String leaseId) {
         return leaseId.substring(0, leaseId.lastIndexOf(47));
      }
   }

   static enum AuthBackend {
      APP_ROLE,
      APP_ID;

      // $FF: synthetic method
      private static AuthBackend[] $values() {
         return new AuthBackend[]{APP_ROLE, APP_ID};
      }
   }
}
