package com.streamsets.pipeline.stage.lib.hive.cache;

import com.google.common.base.Optional;
import com.google.common.cache.CacheLoader;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.lib.hive.HiveQueryExecutor;

public interface HMSCacheSupport {
   HMSCacheLoader newHMSCacheLoader(HiveQueryExecutor var1) throws StageException;

   public abstract static class HMSCacheLoader extends CacheLoader<String, Optional> {
      protected final HiveQueryExecutor executor;

      protected HMSCacheLoader(HiveQueryExecutor executor) {
         this.executor = executor;
      }

      protected abstract HMSCacheInfo loadHMSCacheInfo(String var1) throws StageException;

      public Optional load(String qualifiedTableName) throws StageException {
         boolean doesTableExist = this.executor.executeShowTableQuery(qualifiedTableName);
         return doesTableExist ? Optional.of(this.loadHMSCacheInfo(qualifiedTableName)) : Optional.absent();
      }
   }

   public abstract static class HMSCacheInfo {
      protected Object state;

      HMSCacheInfo(Object state) {
         this.state = state;
      }

      abstract Object getDiff(Object var1) throws StageException;

      abstract void updateState(Object var1) throws StageException;
   }
}
