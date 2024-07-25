package com.streamsets.pipeline.stage.lib.hive.cache;

import com.google.common.base.Optional;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.lib.hive.Errors;
import com.streamsets.pipeline.stage.lib.hive.HiveQueryExecutor;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class HMSCache {
   private Map cacheMap;
   private final LoadingCache tableLocks;

   private HMSCache(Map cacheMap) {
      this.cacheMap = cacheMap;
      this.tableLocks = CacheBuilder.newBuilder().expireAfterAccess(15L, TimeUnit.MINUTES).build(new CacheLoader() {
         public Lock load(String key) throws Exception {
            return new ReentrantLock();
         }
      });
   }

   public static Builder newCacheBuilder() {
      return new Builder();
   }

   private static String keyForLockMap(HMSCacheType type, String qualifiedTableName) {
      return type.name() + "_" + qualifiedTableName;
   }

   public HMSCacheSupport.HMSCacheInfo getIfPresent(HMSCacheType hmsCacheType, String qualifiedTableName) throws StageException {
      if (!this.cacheMap.containsKey(hmsCacheType)) {
         throw new StageException(Errors.HIVE_16, new Object[]{hmsCacheType});
      } else {
         Optional ret = (Optional)((Cache)this.cacheMap.get(hmsCacheType)).getIfPresent(qualifiedTableName);
         return ret == null ? null : (HMSCacheSupport.HMSCacheInfo)ret.orNull();
      }
   }

   public HMSCacheSupport.HMSCacheInfo getOrLoad(HMSCacheType hmsCacheType, String qualifiedTableName, HiveQueryExecutor queryExecutor) throws StageException {
      if (!this.cacheMap.containsKey(hmsCacheType)) {
         throw new StageException(Errors.HIVE_16, new Object[]{hmsCacheType});
      } else {
         HMSCacheSupport.HMSCacheInfo cacheValue = this.getIfPresent(hmsCacheType, qualifiedTableName);
         if (cacheValue != null) {
            return cacheValue;
         } else {
            Lock lock = null;

            HMSCacheSupport.HMSCacheInfo var6;
            try {
               lock = (Lock)this.tableLocks.get(keyForLockMap(hmsCacheType, qualifiedTableName));
               lock.lock();
               cacheValue = this.getIfPresent(hmsCacheType, qualifiedTableName);
               if (cacheValue != null) {
                  var6 = cacheValue;
                  return var6;
               }

               var6 = (HMSCacheSupport.HMSCacheInfo)((Optional)((Cache)this.cacheMap.get(hmsCacheType)).get(qualifiedTableName, () -> {
                  return hmsCacheType.getSupport().newHMSCacheLoader(queryExecutor).load(qualifiedTableName);
               })).orNull();
            } catch (ExecutionException var10) {
               throw new StageException(Errors.HIVE_01, new Object[]{var10});
            } finally {
               if (lock != null) {
                  lock.unlock();
               }

            }

            return var6;
         }
      }
   }

   public void put(HMSCacheType cacheType, String qualifiedTableName, HMSCacheSupport.HMSCacheInfo hmsCacheInfo) throws StageException {
      if (!this.cacheMap.containsKey(cacheType)) {
         throw new StageException(Errors.HIVE_16, new Object[]{cacheType});
      } else {
         ((Cache)this.cacheMap.get(cacheType)).put(qualifiedTableName, Optional.of(hmsCacheInfo));
      }
   }

   public void invalidate(HMSCacheType cacheType, String qualifiedTableName) throws StageException {
      if (!this.cacheMap.containsKey(cacheType)) {
         throw new StageException(Errors.HIVE_16, new Object[]{cacheType});
      } else {
         ((Cache)this.cacheMap.get(cacheType)).invalidate(qualifiedTableName);
      }
   }

   // $FF: synthetic method
   HMSCache(Map x0, Object x1) {
      this(x0);
   }

   public static final class Builder {
      Set cacheTypes;
      long maxCacheSize;

      private Builder() {
         this.cacheTypes = new HashSet();
         this.maxCacheSize = -1L;
      }

      public Builder maxCacheSize(long maxCacheSize) {
         this.maxCacheSize = maxCacheSize;
         return this;
      }

      public Builder addCacheTypeSupport(HMSCacheType cacheType) {
         this.cacheTypes.add(cacheType);
         return this;
      }

      public Builder addCacheTypeSupport(Collection cacheTypes) {
         this.cacheTypes.addAll(cacheTypes);
         return this;
      }

      public HMSCache build() throws StageException {
         Utils.checkArgument(!this.cacheTypes.isEmpty(), "Invalid HMSCache Configuration, Should support at least one type of cache");
         Map cacheMap = new HashMap();
         CacheBuilder cacheBuilder = CacheBuilder.newBuilder();
         if (this.maxCacheSize > 0L) {
            cacheBuilder.maximumSize(this.maxCacheSize);
         }

         Iterator var3 = this.cacheTypes.iterator();

         while(var3.hasNext()) {
            HMSCacheType type = (HMSCacheType)var3.next();
            cacheMap.put(type, cacheBuilder.build());
         }

         return new HMSCache(cacheMap);
      }

      // $FF: synthetic method
      Builder(Object x0) {
         this();
      }
   }
}
