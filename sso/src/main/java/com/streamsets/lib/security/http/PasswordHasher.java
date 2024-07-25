package com.streamsets.lib.security.http;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.collect.ImmutableMap;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.api.impl.Utils;
import java.security.SecureRandom;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import org.apache.commons.codec.binary.Hex;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PasswordHasher {
   private static final Logger LOG = LoggerFactory.getLogger(PasswordHasher.class);
   public static final String RANDOM_ALGORITHM = "SHA1PRNG";
   public static final String HASH_ALGORITHM_V1_V2 = "PBKDF2WithHmacSHA512";
   public static final String HASH_ALGORITHM_V3 = "PBKDF2WithHmacSHA1";
   static final Map SECRET_KEY_FACTORIES;
   private static final SecureRandom SECURE_RANDOM;
   public static final String V1 = "v1";
   public static final String V2 = "v2";
   /** @deprecated */
   @Deprecated
   public static final String V3 = "v3";
   public static final String CONFIG_PREFIX = "passwordHandler.";
   public static final String HASH_VERSION_KEY = "passwordHandler.hashVersion";
   public static final String HASH_VERSION_DEFAULT = "v2";
   public static final String ITERATIONS_KEY = "passwordHandler.iterations";
   public static final int ITERATIONS_DEFAULT = 100000;
   public static final String KEY_LENGTH_KEY = "passwordHandler.keyLength";
   public static final int KEY_LENGTH_DEFAULT = 256;
   private final String hashVersion;
   private final int iterations;
   private final int keyLength;
   private final Cache verifyCache;

   public static Set getSupportedHashVersions() {
      return SECRET_KEY_FACTORIES.keySet();
   }

   public PasswordHasher(Configuration configuration) {
      this.hashVersion = configuration.get("passwordHandler.hashVersion", "v2");
      this.iterations = configuration.get("passwordHandler.iterations", 100000);
      this.keyLength = configuration.get("passwordHandler.keyLength", 256);
      this.verifyCache = CacheBuilder.newBuilder().expireAfterAccess(20L, TimeUnit.MINUTES).build();
   }

   public String[] getRandomValueAndHash() {
      byte[] random = new byte[64];
      SECURE_RANDOM.nextBytes(random);
      String value = Hex.encodeHexString(random);
      String hash = this.getPasswordHash(value, value);
      return new String[]{value, hash};
   }

   @VisibleForTesting
   Cache getVerifyCache() {
      return this.verifyCache;
   }

   public String getPasswordHash(String user, String password) {
      int iterations = this.getIterations();
      byte[] salt = this.getSalt();
      return this.computeHash(this.hashVersion, iterations, salt, this.getValueToHash(this.hashVersion, user, password));
   }

   protected String getValueToHash(String hashVersion, String user, String password) {
      switch (hashVersion) {
         case "v1":
            return password;
         case "v2":
         case "v3":
            return user + "\n" + password;
         default:
            throw new IllegalArgumentException(Utils.format("Invalid/unsupported hash version '{}'", new Object[]{hashVersion}));
      }
   }

   protected String computeHash(String version, int iterations, byte[] salt, String valueTohash) {
      long start = System.currentTimeMillis();

      String var9;
      try {
         Thread.yield();
         PBEKeySpec spec = new PBEKeySpec(valueTohash.toCharArray(), salt, iterations, this.getKeyLength());
         byte[] hash = ((SecretKeyFactory)SECRET_KEY_FACTORIES.get(version)).generateSecret(spec).getEncoded();
         var9 = version + ":" + iterations + ":" + Hex.encodeHexString(salt) + ":" + Hex.encodeHexString(hash);
      } catch (Exception var13) {
         throw new RuntimeException(var13);
      } finally {
         LOG.trace("Computing password hash '{}' with '{}' iterations took '{}msec'", new Object[]{version, iterations, System.currentTimeMillis() - start});
      }

      return var9;
   }

   protected String getHashVersion(String hash) {
      String version = "UNKNOWN";
      int idx = hash.indexOf(":");
      if (idx > -1) {
         version = hash.substring(0, idx);
      }

      return version;
   }

   public boolean verify(String storedPasswordHash, String user, String givenPassword) {
      boolean ok = false;
      String version = this.getHashVersion(storedPasswordHash);
      String valueToHash = this.getValueToHash(version, user, givenPassword);
      String cachedPassword = (String)this.getVerifyCache().getIfPresent(storedPasswordHash);
      if (cachedPassword != null) {
         ok = cachedPassword.equals(valueToHash);
      } else {
         try {
            String[] parts = storedPasswordHash.split(":");
            if (parts.length > 0) {
               switch (version) {
                  case "v1":
                  case "v2":
                  case "v3":
                     if (parts.length == 4) {
                        int hashIterations = Integer.parseInt(parts[1]);
                        byte[] hashSalt = Hex.decodeHex(parts[2].toCharArray());
                        String recomputedHash = this.computeHash(version, hashIterations, hashSalt, valueToHash);
                        ok = storedPasswordHash.equals(recomputedHash);
                        if (ok) {
                           this.getVerifyCache().put(storedPasswordHash, valueToHash);
                        }
                     }
                     break;
                  default:
                     throw new IllegalArgumentException(Utils.format("Invalid/unsupported hash version '{}'", new Object[]{version}));
               }
            }
         } catch (Exception var14) {
            throw new RuntimeException(var14);
         }
      }

      return ok;
   }

   public String getCurrentVersion() {
      return this.hashVersion;
   }

   protected int getIterations() {
      return this.iterations;
   }

   protected int getKeyLength() {
      return this.keyLength;
   }

   protected int getSaltLength() {
      return this.getKeyLength() / 8;
   }

   protected byte[] getSalt() {
      byte[] salt = new byte[this.getSaltLength()];
      SECURE_RANDOM.nextBytes(salt);
      return salt;
   }

   static {
      try {
         SECURE_RANDOM = SecureRandom.getInstance("SHA1PRNG");
      } catch (Exception var4) {
         throw new RuntimeException(var4);
      }

      Map map = new HashMap();

      SecretKeyFactory factory;
      try {
         factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA512");
         map.put("v1", factory);
         map.put("v2", factory);
      } catch (Exception var3) {
         LOG.warn("Algorithm '{}' not available, v1 and v2 hashes are not supported", "PBKDF2WithHmacSHA512");
      }

      try {
         factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1");
         map.put("v3", factory);
      } catch (Exception var2) {
         LOG.warn("Algorithm '{}' not available, v3 hashes are not supported", "PBKDF2WithHmacSHA1");
      }

      if (map.isEmpty()) {
         throw new RuntimeException("There is no hash algorithm available");
      } else {
         SECRET_KEY_FACTORIES = ImmutableMap.copyOf(map);
      }
   }
}
