package com.streamsets.datacollector.runner.explorer;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Preconditions;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.util.concurrent.UncheckedExecutionException;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import com.streamsets.pipeline.lib.util.ExceptionUtils;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

public abstract class AbstractExplorerService implements ExplorerService {
   private final SafeScheduledExecutorService executorService;
   private final Cache explorerCache;

   public AbstractExplorerService(SafeScheduledExecutorService executorService, int cacheMaxSize, int cacheTtlSecs) {
      this(executorService, cacheMaxSize, Duration.of((long)cacheTtlSecs, ChronoUnit.SECONDS));
   }

   @VisibleForTesting
   AbstractExplorerService(SafeScheduledExecutorService executorService, int cacheMaxSize, Duration cacheTtl) {
      this.executorService = executorService;
      this.explorerCache = CacheBuilder.newBuilder().expireAfterAccess(cacheTtl.toMillis(), TimeUnit.MILLISECONDS).removalListener((removalNotification) -> {
         if (removalNotification.getValue() != null) {
            ((Explorer)removalNotification.getValue()).discard();
         }

      }).maximumSize((long)cacheMaxSize).build();
   }

   protected SafeScheduledExecutorService getExecutorService() {
      return this.executorService;
   }

   protected abstract String getExplorerId(String var1, ExplorerService.ExplorerPipeline var2, String var3);

   protected abstract Explorer createExplorer(String var1, String var2, ExplorerService.ExplorerPipeline var3, String var4);

   public Explorer getExplorer(String user, ExplorerService.ExplorerPipeline pipeline, String stageId) {
      Preconditions.checkNotNull(user, "user");
      Preconditions.checkNotNull(pipeline, "pipeline");
      Preconditions.checkNotNull(stageId, "stageId");
      String explorerId = this.getExplorerId(user, pipeline, stageId);

      try {
         return (Explorer)this.explorerCache.get(explorerId, () -> {
            return this.createExplorer(explorerId, user, pipeline, stageId);
         });
      } catch (ExecutionException var6) {
         ExceptionUtils.throwUndeclared(var6.getCause());
         return null;
      }
   }

   public Explorer getExplorer(String searchId) {
      try {
         return (Explorer)this.explorerCache.get(ExplorerUtils.getExplorerId(searchId), () -> {
            throw new IllegalArgumentException("NOT_FOUND");
         });
      } catch (UncheckedExecutionException var3) {
         if (var3.getCause() instanceof IllegalArgumentException && var3.getCause().getMessage().equals("NOT_FOUND")) {
            return null;
         } else {
            ExceptionUtils.throwUndeclared(var3);
            return null;
         }
      } catch (ExecutionException var4) {
         ExceptionUtils.throwUndeclared(var4.getCause());
         return null;
      }
   }

   public void shutdown() {
   }
}
