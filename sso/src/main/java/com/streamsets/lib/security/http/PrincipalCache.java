package com.streamsets.lib.security.http;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import java.util.concurrent.TimeUnit;

public class PrincipalCache {
   private static final Object DUMMY = new Object();
   private final Cache principalsCache;
   private final Cache invalidatedTokens;

   public PrincipalCache(long principalCacheExpirationMillis, long invalidatedTokensCacheExpirationMillis) {
      this.principalsCache = CacheBuilder.newBuilder().expireAfterWrite(principalCacheExpirationMillis, TimeUnit.MILLISECONDS).build();
      this.invalidatedTokens = CacheBuilder.newBuilder().expireAfterWrite(invalidatedTokensCacheExpirationMillis, TimeUnit.MILLISECONDS).build();
   }

   public SSOPrincipal get(String tokenAndComponentId) {
      return (SSOPrincipal)this.principalsCache.getIfPresent(tokenAndComponentId);
   }

   public boolean isInvalid(String tokenAndComponentId) {
      return this.invalidatedTokens.getIfPresent(tokenAndComponentId) != null;
   }

   public synchronized boolean put(String tokenAndComponentId, SSOPrincipal principal) {
      boolean cached = false;
      if (this.invalidatedTokens.getIfPresent(tokenAndComponentId) == null && this.principalsCache.getIfPresent(tokenAndComponentId) == null) {
         this.principalsCache.put(tokenAndComponentId, principal);
         cached = true;
      }

      return cached;
   }

   public synchronized boolean invalidate(String tokenAndComponentId) {
      boolean invalidate = false;
      if (!this.isInvalid(tokenAndComponentId)) {
         this.principalsCache.invalidate(tokenAndComponentId);
         this.invalidatedTokens.put(tokenAndComponentId, DUMMY);
         invalidate = true;
      }

      return invalidate;
   }

   public void clear() {
      this.invalidatedTokens.invalidateAll();
      this.principalsCache.invalidateAll();
   }
}
