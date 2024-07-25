package com.streamsets.datacollector.execution.snapshot.cache;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.streamsets.datacollector.execution.Snapshot;
import com.streamsets.datacollector.execution.SnapshotInfo;
import com.streamsets.datacollector.execution.SnapshotStore;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.datacollector.util.LockCache;
import com.streamsets.datacollector.util.PipelineException;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import javax.inject.Inject;

public class CacheSnapshotStore implements SnapshotStore {
   private static final String CACHE_KAY_SEPARATOR = "::";
   private final SnapshotStore snapshotStore;
   private final LoadingCache snapshotStateCache;
   private final LockCache lockCache;

   @Inject
   public CacheSnapshotStore(SnapshotStore snapshotStore, LockCache lockCache) {
      this.snapshotStore = snapshotStore;
      this.lockCache = lockCache;
      this.snapshotStateCache = CacheBuilder.newBuilder().maximumSize(100L).expireAfterAccess(10L, TimeUnit.MINUTES).build(new CacheLoader<String, SnapshotInfo>() {
         public SnapshotInfo load(String cacheKey) throws Exception {
            return CacheSnapshotStore.this.loadSnapshotInfo(cacheKey);
         }
      });
   }

   public SnapshotInfo create(String user, String name, String rev, String id, String label, boolean failureSnapshot) throws PipelineException {
      synchronized(this.lockCache.getLock(name)) {
         SnapshotInfo snapshotInfo = this.snapshotStore.create(user, name, rev, id, label, failureSnapshot);
         this.snapshotStateCache.put(this.getCacheKey(name, rev, id), snapshotInfo);
         return snapshotInfo;
      }
   }

   public SnapshotInfo save(String name, String rev, String id, long batchNumber, List snapshotBatches) throws PipelineException {
      synchronized(this.lockCache.getLock(name)) {
         SnapshotInfo var10000;
         try {
            SnapshotInfo snapshotInfo = this.getSnapshotInfoFromCache(name, rev, id);
            if (snapshotInfo == null) {
               throw new PipelineException(ContainerError.CONTAINER_0605, new Object[0]);
            }

            SnapshotInfo updatedSnapshotInfo = this.snapshotStore.save(name, rev, id, batchNumber, snapshotBatches);
            this.snapshotStateCache.put(this.getCacheKey(name, rev, id), updatedSnapshotInfo);
            var10000 = updatedSnapshotInfo;
         } catch (ExecutionException var11) {
            throw new PipelineException(ContainerError.CONTAINER_0600, new Object[]{id, name, rev, var11.toString(), var11});
         }

         return var10000;
      }
   }

   public SnapshotInfo updateLabel(String name, String rev, String id, String snapshotLabel) throws PipelineException {
      return this.snapshotStore.updateLabel(name, rev, id, snapshotLabel);
   }

   public Snapshot get(String name, String rev, String id) throws PipelineException {
      return this.snapshotStore.get(name, rev, id);
   }

   public SnapshotInfo getInfo(String name, String rev, String id) throws PipelineException {
      synchronized(this.lockCache.getLock(name)) {
         SnapshotInfo var10000;
         try {
            var10000 = (SnapshotInfo)this.snapshotStateCache.get(this.getCacheKey(name, rev, id));
         } catch (ExecutionException var7) {
            return null;
         }

         return var10000;
      }
   }

   public List getSummaryForPipeline(String name, String rev) throws PipelineException {
      synchronized(this.lockCache.getLock(name)) {
         List summaryForPipeline = this.snapshotStore.getSummaryForPipeline(name, rev);
         Iterator var5 = summaryForPipeline.iterator();

         while(var5.hasNext()) {
            SnapshotInfo snapshotInfo = (SnapshotInfo)var5.next();
            this.snapshotStateCache.put(this.getCacheKey(name, rev, snapshotInfo.getId()), snapshotInfo);
         }

         return summaryForPipeline;
      }
   }

   public void deleteSnapshot(String name, String rev, String id) throws PipelineException {
      synchronized(this.lockCache.getLock(name)) {
         this.snapshotStateCache.invalidate(this.getCacheKey(name, rev, id));
         this.snapshotStore.deleteSnapshot(name, rev, id);
      }
   }

   private String getCacheKey(String name, String rev, String id) {
      return name + "::" + rev + "::" + id;
   }

   private SnapshotInfo loadSnapshotInfo(String cacheKey) throws Exception {
      String[] split = cacheKey.split("::");
      SnapshotInfo info = this.snapshotStore.getInfo(split[0], split[1], split[2]);
      if (info == null) {
         throw new StatusInfoNotFoundException();
      } else {
         return info;
      }
   }

   private SnapshotInfo getSnapshotInfoFromCache(String name, String rev, String id) throws ExecutionException {
      SnapshotInfo snapshotInfo = null;

      try {
         snapshotInfo = (SnapshotInfo)this.snapshotStateCache.get(this.getCacheKey(name, rev, id));
      } catch (ExecutionException var6) {
         if (!(var6.getCause() instanceof StatusInfoNotFoundException)) {
            throw var6;
         }
      }

      return snapshotInfo;
   }

   public SnapshotInfo updateLabelFromRunHistory(String jobId, String jobRunCount, String id, String snapshotLabel) throws PipelineException {
      return this.snapshotStore.updateLabelFromRunHistory(jobId, jobRunCount, id, snapshotLabel);
   }

   public Snapshot getFromRunHistory(String jobId, String jobRunCount, String id) throws PipelineException {
      return this.snapshotStore.getFromRunHistory(jobId, jobRunCount, id);
   }

   public SnapshotInfo getInfoFromRunHistory(String jobId, String jobRunCount, String id) throws PipelineException {
      return this.snapshotStore.getInfoFromRunHistory(jobId, jobRunCount, id);
   }

   public List getSummaryForPipelineFromRunHistory(String jobId, String jobRunCount) throws PipelineException {
      return this.snapshotStore.getSummaryForPipelineFromRunHistory(jobId, jobRunCount);
   }

   public void deleteSnapshotFromRunHistory(String jobId, String jobRunCount, String id) throws PipelineException {
      this.snapshotStore.deleteSnapshotFromRunHistory(jobId, jobRunCount, id);
   }

   static class StatusInfoNotFoundException extends Exception {
   }
}
