package com.streamsets.datacollector.credential.javakeystore;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.io.DataStore;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.credential.CredentialStore;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.api.credential.ManagedCredentialStore;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.apache.commons.io.output.CloseShieldOutputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class AbstractJavaKeyStoreCredentialStore implements ManagedCredentialStore {
   private static final Logger LOG = LoggerFactory.getLogger(AbstractJavaKeyStoreCredentialStore.class);
   private static final Set VALID_KEYSTORE_TYPES = new HashSet();
   static final String KEYSTORE_TYPE_KEY = "keystore.type";
   static final String KEYSTORE_FILE_KEY = "keystore.file";
   static final String KEYSTORE_PASSWORD_KEY = "keystore.storePassword";
   static final String KEYSTORE_REFRESH_WAIT_MILLIS = "keystore.file.min.refresh.millis";
   static final long KEYSTORE_REFRESH_WAIT_MILLIS_DEFAULT = 10000L;
   public static final String DEFAULT_SDC_GROUP = "all";
   public static final List DEFAULT_SDC_GROUP_AS_LIST = Collections.singletonList("all");
   private CredentialStore.Context context;
   private String keystoreType;
   private String keystorePassword;
   private File keyStoreFile;
   private long keystoreRefreshWaitMillis;
   protected JKSManager manager;

   public List init(CredentialStore.Context context) {
      List issues = new ArrayList();
      this.context = context;
      this.keystoreType = context.getConfig("keystore.type");
      if (this.keystoreType == null) {
         issues.add(context.createConfigIssue(Errors.JKS_CRED_STORE_000, new Object[]{"keystore.type"}));
      } else if (!VALID_KEYSTORE_TYPES.contains(this.keystoreType.toUpperCase())) {
         issues.add(context.createConfigIssue(Errors.JKS_CRED_STORE_002, new Object[]{this.keystoreType}));
      }

      String fileName = context.getConfig("keystore.file");
      if (fileName == null) {
         issues.add(context.createConfigIssue(Errors.JKS_CRED_STORE_000, new Object[]{"keystore.file"}));
      } else {
         this.keyStoreFile = new File(fileName);
         if (!this.keyStoreFile.isAbsolute()) {
            this.keyStoreFile = new File(context.getStreamSetsConfigDir(), fileName);
         }

         this.manager = this.createManager();
      }

      this.keystorePassword = context.getConfig("keystore.storePassword");
      if (this.keystorePassword == null) {
         issues.add(context.createConfigIssue(Errors.JKS_CRED_STORE_000, new Object[]{"keystore.storePassword"}));
      }

      this.keystoreRefreshWaitMillis = context.getConfig("keystore.file.min.refresh.millis") == null ? 10000L : Long.parseLong(context.getConfig("keystore.file.min.refresh.millis"));

      try {
         this.manager.initOrCreateKeyStore();
      } catch (Exception var5) {
         LOG.error("Error initializing Key store", var5);
         issues.add(context.createConfigIssue(Errors.JKS_CRED_STORE_005, new Object[]{var5.getMessage()}));
      }

      return issues;
   }

   CredentialStore.Context getContext() {
      return this.context;
   }

   @VisibleForTesting
   public File getKeyStoreFile() {
      return this.keyStoreFile;
   }

   String getKeystoreType() {
      return this.keystoreType;
   }

   String getKeystorePassword() {
      return this.keystorePassword;
   }

   @VisibleForTesting
   public JKSManager createManager() {
      return new JKSManager();
   }

   public CredentialValue get(String group, String name, String credentialStoreOptions) throws StageException {
      Utils.checkNotNull(group, "group cannot be NULL");
      Utils.checkNotNull(name, "name cannot be NULL");
      CredentialValue credential = new JksCredentialValue(name);
      credential.get();
      return credential;
   }

   public void destroy() {
   }

   @VisibleForTesting
   public long now() {
      return System.currentTimeMillis();
   }

   public void store(List groups, String name, String credentialValue) throws StageException {
      Utils.checkNotNull(name, "name cannot be NULL");
      Utils.checkNotNull(credentialValue, "credential cannot be NULL");

      try {
         SecretKey secret = new SecretKeySpec(credentialValue.getBytes(StandardCharsets.UTF_8), "AES");
         this.manager.addOrUpdateEntry(name, secret);
      } catch (Exception var5) {
         throw new RuntimeException(var5);
      }
   }

   public void delete(String name) throws StageException {
      Utils.checkNotNull(name, "name cannot be NULL");
      this.manager.deleteEntry(name);
   }

   public List getNames() throws StageException {
      List aliases = new ArrayList();

      try {
         KeyStore keyStore = this.manager.getKeyStore();
         if (keyStore != null) {
            Enumeration it = keyStore.aliases();

            while(it.hasMoreElements()) {
               aliases.add((String)it.nextElement());
            }
         }

         return aliases;
      } catch (Exception var4) {
         throw new RuntimeException(var4);
      }
   }

   static {
      VALID_KEYSTORE_TYPES.add("JCEKS");
      VALID_KEYSTORE_TYPES.add("PKCS12");
   }

   public class JKSManager {
      private volatile long keystoreTimestamp;
      private volatile KeyStore keyStore;
      private ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

      @VisibleForTesting
      long getKeystoreTimestamp() {
         return this.keystoreTimestamp;
      }

      KeyStore getKeyStore() {
         if (this.needsToReloadKeyStore()) {
            this.keyStore = this.loadKeyStore();
         }

         return this.keyStore;
      }

      @VisibleForTesting
      boolean isKeyStoreExists() {
         return this.getKeyStore() != null;
      }

      public void initOrCreateKeyStore() {
         this.lock.writeLock().lock();

         try {
            if (this.needsToReloadKeyStore()) {
               this.keyStore = this.loadKeyStore();
            }

            if (this.keyStore == null) {
               this.keyStore = this.createKeyStore();
            }
         } finally {
            this.lock.writeLock().unlock();
         }

      }

      @VisibleForTesting
      boolean needsToReloadKeyStore() {
         this.lock.readLock().lock();

         boolean var1;
         try {
            var1 = this.keyStore == null || AbstractJavaKeyStoreCredentialStore.this.getKeyStoreFile().lastModified() > this.getKeystoreTimestamp() && AbstractJavaKeyStoreCredentialStore.this.now() - AbstractJavaKeyStoreCredentialStore.this.getKeyStoreFile().lastModified() > AbstractJavaKeyStoreCredentialStore.this.keystoreRefreshWaitMillis;
         } finally {
            this.lock.readLock().unlock();
         }

         return var1;
      }

      private KeyStore createKeyStore() {
         this.lock.writeLock().lock();

         KeyStore var2;
         try {
            KeyStore kStore = KeyStore.getInstance(AbstractJavaKeyStoreCredentialStore.this.getKeystoreType());
            kStore.load((KeyStore.LoadStoreParameter)null);
            var2 = kStore;
         } catch (Exception var6) {
            throw new RuntimeException(var6);
         } finally {
            this.lock.writeLock().unlock();
         }

         return var2;
      }

      @VisibleForTesting
      KeyStore loadKeyStore() {
         KeyStore kStore = null;
         this.lock.readLock().lock();

         KeyStore var15;
         try {
            if (AbstractJavaKeyStoreCredentialStore.this.keyStoreFile.exists()) {
               this.keystoreTimestamp = AbstractJavaKeyStoreCredentialStore.this.keyStoreFile.lastModified();
               DataStore dataStore = new DataStore(AbstractJavaKeyStoreCredentialStore.this.keyStoreFile);

               try {
                  InputStream is = dataStore.getInputStream();

                  try {
                     kStore = KeyStore.getInstance(AbstractJavaKeyStoreCredentialStore.this.getKeystoreType());
                     kStore.load(is, AbstractJavaKeyStoreCredentialStore.this.getKeystorePassword().toCharArray());
                     AbstractJavaKeyStoreCredentialStore.LOG.debug("Loaded keystore '{}'", AbstractJavaKeyStoreCredentialStore.this.keyStoreFile);
                  } catch (Throwable var12) {
                     if (is != null) {
                        try {
                           is.close();
                        } catch (Throwable var11) {
                           var12.addSuppressed(var11);
                        }
                     }

                     throw var12;
                  }

                  if (is != null) {
                     is.close();
                  }
               } catch (Exception var13) {
                  AbstractJavaKeyStoreCredentialStore.LOG.error("Failed to load keystore '{}': ", AbstractJavaKeyStoreCredentialStore.this.keyStoreFile, var13);
                  kStore = null;
               }
            }

            var15 = kStore;
         } finally {
            this.lock.readLock().unlock();
         }

         return var15;
      }

      private void persistStore() throws IOException {
         this.lock.writeLock().lock();

         try {
            DataStore dataStore = new DataStore(AbstractJavaKeyStoreCredentialStore.this.keyStoreFile);

            try {
               OutputStream os = dataStore.getOutputStream();

               try {
                  OutputStream csos = new CloseShieldOutputStream(os);
                  this.keyStore.store(csos, AbstractJavaKeyStoreCredentialStore.this.getKeystorePassword().toCharArray());
                  dataStore.commit(os);
               } catch (Throwable var20) {
                  if (os != null) {
                     try {
                        os.close();
                     } catch (Throwable var19) {
                        var20.addSuppressed(var19);
                     }
                  }

                  throw var20;
               }

               if (os != null) {
                  os.close();
               }
            } catch (IOException var21) {
               throw var21;
            } catch (Exception var22) {
               throw new IOException(var22);
            } finally {
               dataStore.release();
            }
         } finally {
            this.lock.writeLock().unlock();
         }

      }

      private void deleteEntry(String name) {
         this.lock.writeLock().lock();

         try {
            AbstractJavaKeyStoreCredentialStore.this.manager.initOrCreateKeyStore();
            if (this.keyStore.getKey(name, AbstractJavaKeyStoreCredentialStore.this.getKeystorePassword().toCharArray()) == null) {
               throw new IOException(Utils.format("Credential Store '{}', alias '{}' not found", new Object[]{AbstractJavaKeyStoreCredentialStore.this.getContext().getId(), name}));
            }

            this.keyStore.deleteEntry(name);
            this.persistStore();
         } catch (Exception var6) {
            throw new RuntimeException(var6);
         } finally {
            this.lock.writeLock().unlock();
         }

      }

      @VisibleForTesting
      public KeyStore.SecretKeyEntry getEntry(String name) throws Exception {
         this.lock.readLock().lock();

         KeyStore.SecretKeyEntry var2;
         try {
            if (this.keyStore != null) {
               var2 = (KeyStore.SecretKeyEntry)this.getKeyStore().getEntry(name, new KeyStore.PasswordProtection(AbstractJavaKeyStoreCredentialStore.this.getKeystorePassword().toCharArray()));
               return var2;
            }

            var2 = null;
         } finally {
            this.lock.readLock().unlock();
         }

         return var2;
      }

      private void addOrUpdateEntry(String name, SecretKey secret) {
         this.lock.writeLock().lock();

         try {
            AbstractJavaKeyStoreCredentialStore.this.manager.initOrCreateKeyStore();
            this.keyStore.setEntry(name, new KeyStore.SecretKeyEntry(secret), new KeyStore.PasswordProtection(AbstractJavaKeyStoreCredentialStore.this.getKeystorePassword().toCharArray()));
            this.persistStore();
         } catch (Exception var7) {
            throw new RuntimeException(var7);
         } finally {
            this.lock.writeLock().unlock();
         }

      }
   }

   class JksCredentialValue implements CredentialValue {
      private final String name;

      JksCredentialValue(String name) {
         this.name = name;
      }

      public String get() throws StageException {
         String credential = null;
         if (!AbstractJavaKeyStoreCredentialStore.this.manager.isKeyStoreExists()) {
            throw new StageException(Errors.JKS_CRED_STORE_003, new Object[]{this.name});
         } else {
            try {
               KeyStore.SecretKeyEntry entry = AbstractJavaKeyStoreCredentialStore.this.manager.getEntry(this.name);
               if (entry != null) {
                  credential = new String(entry.getSecretKey().getEncoded(), StandardCharsets.UTF_8);
                  return credential;
               } else {
                  throw new StageException(Errors.JKS_CRED_STORE_003, new Object[]{this.name});
               }
            } catch (Exception var3) {
               throw new StageException(Errors.JKS_CRED_STORE_004, new Object[]{this.name, var3});
            }
         }
      }

      public String toString() {
         return "JksCredentialValue{}";
      }
   }
}
