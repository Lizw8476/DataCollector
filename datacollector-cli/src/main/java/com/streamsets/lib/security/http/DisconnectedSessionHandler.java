package com.streamsets.lib.security.http;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import java.util.concurrent.TimeUnit;

public class DisconnectedSessionHandler {
   private final Cache principalsCache;

   public DisconnectedSessionHandler() {
      this.principalsCache = CacheBuilder.newBuilder().expireAfterWrite(24L, TimeUnit.HOURS).build();
   }

   public void add(SSOPrincipal principal) {
      this.principalsCache.put(principal.getTokenStr(), principal);
   }

   public SSOPrincipal get(String token) {
      return (SSOPrincipal)this.principalsCache.getIfPresent(token);
   }

   public void remove(String token) {
      this.principalsCache.invalidate(token);
   }
}
