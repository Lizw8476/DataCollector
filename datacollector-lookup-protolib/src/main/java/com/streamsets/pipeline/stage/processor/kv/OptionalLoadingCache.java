package com.streamsets.pipeline.stage.processor.kv;

import com.google.common.cache.CacheStats;
import com.google.common.cache.LoadingCache;
import com.google.common.collect.ImmutableMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ExecutionException;
import javax.annotation.Nullable;

public class OptionalLoadingCache implements LoadingCache<Object, Optional> {
   private final boolean cacheMissingValues;
   private final LoadingCache delegate;
   private final Optional defaultValue;

   public OptionalLoadingCache(boolean cacheMissingValues, LoadingCache loadingCache, Optional defaultValue) {
      this.cacheMissingValues = cacheMissingValues;
      this.delegate = loadingCache;
      this.defaultValue = defaultValue;
   }

   private Optional valueOrDefault(Object key, Optional value) {
      if (value.isPresent()) {
         return value;
      } else {
         if (!this.cacheMissingValues) {
            this.delegate.invalidate(key);
         }

         return this.defaultValue;
      }
   }

   public Optional get(Object key) throws ExecutionException {
      return this.valueOrDefault(key, (Optional)this.delegate.get(key));
   }

   public Optional getUnchecked(Object key) {
      return this.valueOrDefault(key, (Optional)this.delegate.getUnchecked(key));
   }

   public ImmutableMap getAll(Iterable keys) throws ExecutionException {
      throw new UnsupportedOperationException("getAll");
   }

   public Optional apply(Object key) {
      return this.getUnchecked(key);
   }

   public void refresh(Object key) {
      this.delegate.refresh(key);
   }

   public ConcurrentMap asMap() {
      return this.delegate.asMap();
   }

   @Nullable
   public Optional getIfPresent(Object key) {
      return (Optional)this.delegate.getIfPresent(key);
   }

   public Optional get(Object key, Callable valueLoader) throws ExecutionException {
      return this.valueOrDefault(key, (Optional)this.delegate.get(key, valueLoader));
   }

   public ImmutableMap getAllPresent(Iterable keys) {
      return this.delegate.getAllPresent(keys);
   }

   public void put(Object key, Optional value) {
      this.delegate.put(key, value);
   }

   public void putAll(Map m) {
      this.delegate.putAll(m);
   }

   public void invalidate(Object key) {
      this.delegate.invalidate(key);
   }

   public void invalidateAll(Iterable keys) {
      this.delegate.invalidateAll(keys);
   }

   public void invalidateAll() {
      this.delegate.invalidateAll();
   }

   public long size() {
      return this.delegate.size();
   }

   public CacheStats stats() {
      return this.delegate.stats();
   }

   public void cleanUp() {
      this.delegate.cleanUp();
   }
}
