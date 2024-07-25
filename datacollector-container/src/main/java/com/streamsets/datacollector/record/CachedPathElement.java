package com.streamsets.datacollector.record;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import java.util.List;
import java.util.function.Supplier;

public class CachedPathElement {
   private static ThreadLocal threadLocalCache = ThreadLocal.withInitial(new Supplier() {
      public LoadingCache get() {
         return CacheBuilder.newBuilder().maximumSize(1000L).build(new CacheLoader<String, List>() {
            public List load(String key) throws Exception {
               return PathElement.parse(key, true);
            }
         });
      }
   });

   public static List parse(String fieldPath) {
      return (List)((LoadingCache)threadLocalCache.get()).getUnchecked(fieldPath);
   }
}
