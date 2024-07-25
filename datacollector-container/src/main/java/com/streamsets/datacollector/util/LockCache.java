package com.streamsets.datacollector.util;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import javax.inject.Inject;

public class LockCache {
   private LoadingCache cache = CacheBuilder.newBuilder().weakValues().build(new CacheLoader<Object, Object>() {
      public Object load(Object key) {
         return new Object();
      }
   });

   public Object getLock(Object resource) {
      return this.cache.getUnchecked(resource);
   }
}
