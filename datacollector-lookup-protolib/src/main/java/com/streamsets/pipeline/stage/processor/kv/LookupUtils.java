package com.streamsets.pipeline.stage.processor.kv;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.streamsets.pipeline.api.impl.Utils;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Optional;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LookupUtils {
   private static final Logger LOG = LoggerFactory.getLogger(LookupUtils.class);

   private LookupUtils() {
   }

   public static @NotNull LoadingCache buildCache(CacheLoader cacheLoader, CacheConfig conf) {
      if (conf.retryOnCacheMiss) {
         throw new IllegalArgumentException("This stage does not support retry on cache miss feature.");
      } else {
         return createBuilder(conf).build(cacheLoader);
      }
   }

   public static @NotNull LoadingCache buildCache(CacheLoader cacheLoader, CacheConfig conf, Optional defaultValue) {
      return new OptionalLoadingCache(!conf.retryOnCacheMiss, createBuilder(conf).build(cacheLoader), defaultValue);
   }

   private static CacheBuilder createBuilder(CacheConfig conf) {
      CacheBuilder cacheBuilder = CacheBuilder.newBuilder();
      if (!conf.enabled) {
         conf.maxSize = 0L;
      } else if (conf.maxSize == -1L) {
         conf.maxSize = Long.MAX_VALUE;
      }

      if (LOG.isDebugEnabled()) {
         try {
            Method m = CacheBuilder.class.getMethod("recordStats");
            if (m != null) {
               m.invoke(cacheBuilder);
            }
         } catch (IllegalAccessException | InvocationTargetException | NoSuchMethodException var3) {
         }
      }

      if (conf.evictionPolicyType == EvictionPolicyType.EXPIRE_AFTER_ACCESS) {
         cacheBuilder.maximumSize(conf.maxSize).expireAfterAccess(conf.expirationTime, conf.timeUnit);
      } else {
         if (conf.evictionPolicyType != EvictionPolicyType.EXPIRE_AFTER_WRITE) {
            throw new IllegalArgumentException(Utils.format("Unrecognized EvictionPolicyType: '{}'", new Object[]{conf.evictionPolicyType}));
         }

         cacheBuilder.maximumSize(conf.maxSize).expireAfterWrite(conf.expirationTime, conf.timeUnit);
      }

      return cacheBuilder;
   }
}
