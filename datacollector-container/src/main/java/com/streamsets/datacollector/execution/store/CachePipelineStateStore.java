package com.streamsets.datacollector.execution.store;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.streamsets.datacollector.execution.PipelineState;
import com.streamsets.datacollector.execution.PipelineStateStore;
import com.streamsets.datacollector.execution.PipelineStatus;
import com.streamsets.datacollector.store.PipelineStoreException;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.pipeline.api.ExecutionMode;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import javax.inject.Inject;

public class CachePipelineStateStore implements PipelineStateStore {
   private static final String PIPELINE_STATE_CACHE_MAXIMUM_SIZE = "store.pipeline.state.cache.maximum.size";
   private static final int PIPELINE_STATE_CACHE_MAXIMUM_SIZE_DEFAULT = 100;
   private static final String PIPELINE_STATE_CACHE_EXPIRE_AFTER_ACCESS = "store.pipeline.state.cache.expire.after.access";
   private static final int PIPELINE_STATE_CACHE_EXPIRE_AFTER_ACCESS_DEFAULT = 10;
   private final Configuration configuration;
   private LoadingCache pipelineStateCache;
   private final PipelineStateStore pipelineStateStore;
   private static final String NAME_AND_REV_SEPARATOR = "::";

   @Inject
   public CachePipelineStateStore(PipelineStateStore pipelineStateStore, Configuration conf) {
      this.pipelineStateStore = pipelineStateStore;
      this.configuration = conf;
   }

   public void init() {
      this.pipelineStateCache = CacheBuilder.newBuilder().maximumSize((long)this.configuration.get("store.pipeline.state.cache.maximum.size", 100)).expireAfterAccess((long)this.configuration.get("store.pipeline.state.cache.expire.after.access", 10), TimeUnit.MINUTES).build(new CacheLoader<String, PipelineState>() {
         public PipelineState load(String nameAndRev) throws Exception {
            return CachePipelineStateStore.this.pipelineStateStore.getState(CachePipelineStateStore.this.getName(nameAndRev), CachePipelineStateStore.this.getRev(nameAndRev));
         }
      });
      this.pipelineStateStore.init();
   }

   public void destroy() {
      this.pipelineStateCache.invalidateAll();
      this.pipelineStateStore.destroy();
   }

   public PipelineState edited(String user, String name, String rev, ExecutionMode executionMode, boolean isRemote, Map metadata) throws PipelineStoreException {
      PipelineState pipelineState = this.pipelineStateStore.edited(user, name, rev, executionMode, isRemote, metadata);
      if (pipelineState != null) {
         this.pipelineStateCache.put(this.getNameAndRevString(name, rev), pipelineState);
      }

      return pipelineState;
   }

   public void delete(String name, String rev) throws PipelineStoreException {
      this.pipelineStateStore.delete(name, rev);
      this.pipelineStateCache.invalidate(this.getNameAndRevString(name, rev));
   }

   public PipelineState saveState(String user, String name, String rev, PipelineStatus status, String message, Map attributes, ExecutionMode executionMode, String metrics, int retryAttempt, long nextRetryTimeStamp) throws PipelineStoreException {
      PipelineState pipelineState = this.pipelineStateStore.saveState(user, name, rev, status, message, attributes, executionMode, metrics, retryAttempt, nextRetryTimeStamp);
      this.pipelineStateCache.put(this.getNameAndRevString(name, rev), pipelineState);
      return pipelineState;
   }

   public PipelineState getState(String name, String rev) throws PipelineStoreException {
      try {
         return (PipelineState)this.pipelineStateCache.get(this.getNameAndRevString(name, rev));
      } catch (ExecutionException var4) {
         if (var4.getCause() instanceof RuntimeException) {
            throw (RuntimeException)var4.getCause();
         } else if (var4.getCause() instanceof PipelineStoreException) {
            throw (PipelineStoreException)var4.getCause();
         } else {
            throw new PipelineStoreException(ContainerError.CONTAINER_0114, new Object[]{var4.toString(), var4});
         }
      }
   }

   public PipelineState getStateFromRunHistory(String jobId, String jobRunCount) throws PipelineStoreException {
      return this.pipelineStateStore.getStateFromRunHistory(jobId, jobRunCount);
   }

   public List getHistory(String name, String rev, boolean fromBeginning) throws PipelineStoreException {
      return this.pipelineStateStore.getHistory(name, rev, fromBeginning);
   }

   public void deleteHistory(String name, String rev) {
      this.pipelineStateStore.deleteHistory(name, rev);
   }

   private String getNameAndRevString(String name, String rev) {
      return name + "::" + rev;
   }

   private String getName(String nameAndRevString) {
      return nameAndRevString.split("::")[0];
   }

   private String getRev(String nameAndRevString) {
      return nameAndRevString.split("::")[1];
   }
}
