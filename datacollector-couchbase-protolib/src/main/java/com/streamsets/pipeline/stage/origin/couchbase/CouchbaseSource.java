package com.streamsets.pipeline.stage.origin.couchbase;

import com.google.common.base.Throwables;
import com.google.common.util.concurrent.RateLimiter;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BasePushSource;
import com.streamsets.pipeline.lib.couchbase.CouchbaseAdapter;
import com.streamsets.pipeline.lib.couchbase.CouchbaseAdapterLoader;
import com.streamsets.pipeline.lib.couchbase.Errors;
import com.streamsets.pipeline.lib.couchbase.ValidationErrors;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.stream.IntStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CouchbaseSource extends BasePushSource {
   private static final Logger LOG = LoggerFactory.getLogger(CouchbaseSource.class);
   private final CouchbaseAdapter adapter;
   private final CouchbaseSourceConfigBean config;
   private CouchbaseSourceAccessor accessor;
   private List locations;
   private EventHandler eventHandler;
   private RateLimiter queryRateLimiter;
   private ExecutorService executorService;

   public CouchbaseSource(CouchbaseSourceConfigBean config) {
      this.config = config;
      this.adapter = CouchbaseAdapterLoader.adapter();
   }

   protected List init() {
      List issues = super.init();
      if (!this.adapter.isSupportedStage(this.getContext())) {
         throw new StageException(ValidationErrors.COUCHBASE_VALIDATION_18, new Object[]{((PushSource.Context)this.getContext()).getStageInfo().getName(), this.adapter.version()});
      } else {
         this.accessor = this.adapter.createAccessor(this.config, (PushSource.Context)this.getContext());
         issues.addAll(this.accessor.init());
         if (this.config.locationConfigList.isEmpty()) {
            issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.COUCHBASE.name(), "config.locationConfigList", Errors.COUCHBASE_45, new Object[0]));
         }

         if (issues.isEmpty()) {
            this.locations = new ArrayList();
            Iterator var2 = this.config.locationConfigList.iterator();

            while(var2.hasNext()) {
               CouchbaseLocationSelectConfig locationConfig = (CouchbaseLocationSelectConfig)var2.next();
               CouchbaseLocationSelect location = new CouchbaseLocationSelect(locationConfig.bucket, locationConfig.scope, locationConfig.collection, locationConfig.where, locationConfig.order);
               issues.addAll(location.init(this.getContext(), this.accessor, Groups.COUCHBASE.name(), "config.locationConfigList"));
               if (issues.isEmpty()) {
                  if (this.locations.contains(location)) {
                     issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.COUCHBASE.name(), "config.locationConfigList", Errors.COUCHBASE_41, new Object[]{this.locations.get(this.locations.indexOf(location)), location}));
                  } else {
                     this.locations.add(location);
                  }
               }
            }
         }

         if (issues.isEmpty()) {
            this.eventHandler = this.createEventHandler(this.locations);
            this.queryRateLimiter = this.createQueryRateLimiter(this.config.queriesPerSecond);
         }

         return issues;
      }
   }

   public int getNumberOfThreads() {
      return this.config.numThreads;
   }

   private EventHandler createEventHandler(List locations) {
      return new EventHandler((PushSource.Context)this.getContext(), locations);
   }

   private RateLimiter createQueryRateLimiter(int queriesPerSecond) {
      BigDecimal rateLimit = new BigDecimal(queriesPerSecond);
      return rateLimit.signum() < 1 ? null : RateLimiter.create(rateLimit.doubleValue());
   }

   public void produce(Map lastSourceOffset, int maxBatchSize) throws StageException {
      int batchSize = Math.min(this.config.maxBatchSize, maxBatchSize);
      if (!((PushSource.Context)this.getContext()).isPreview() && this.config.maxBatchSize > maxBatchSize) {
         ((PushSource.Context)this.getContext()).reportError(Errors.COUCHBASE_39, new Object[]{this.config.maxBatchSize, maxBatchSize});
      }

      CouchbaseOffsetManager offsetManager = new CouchbaseOffsetManager((PushSource.Context)this.getContext(), this.accessor, this.eventHandler);
      offsetManager.init(lastSourceOffset, this.locations);
      this.executorService = new SafeScheduledExecutorService(this.getNumberOfThreads(), "Couchbase Source Runner - ");
      ExecutorCompletionService completionService = new ExecutorCompletionService(this.executorService);

      try {
         IntStream.range(0, this.getNumberOfThreads()).forEach((threadNumber) -> {
            CouchbaseRunnable readerRunnable = (new CouchbaseRunnable.Builder()).setContext((PushSource.Context)this.getContext()).setThreadNumber(threadNumber).setCouchbaseAccessor(this.accessor).setOffsetManager(offsetManager).setQueryRateLimiter(this.queryRateLimiter).setMaxBatchSize(batchSize).build();
            completionService.submit(readerRunnable, null);
         });

         for(int i = 0; i < this.getNumberOfThreads(); ++i) {
            try {
               completionService.take().get();
            } catch (ExecutionException var13) {
               LOG.error("ExecutionException when attempting to wait for all runnables to complete, after context was stopped: {}", var13.getMessage(), var13);
               Throwable rootCause = Throwables.getRootCause(var13);
               if (rootCause instanceof StageException) {
                  throw (StageException)rootCause;
               }

               throw new StageException(Errors.COUCHBASE_40, new Object[]{rootCause});
            } catch (InterruptedException var14) {
               LOG.error("InterruptedException when attempting to wait for all runnables to complete, after context was stopped: {}", var14.getMessage(), var14);
               Thread.currentThread().interrupt();
            }
         }
      } finally {
         this.shutdownExecutorsIfNeeded();
      }

   }

   private void shutdownExecutorsIfNeeded() {
      Optional.ofNullable(this.executorService).ifPresent((executor) -> {
         if (!executor.isTerminated()) {
            LOG.info("Shutting down Couchbase Executor Service");
            executor.shutdown();
         }

      });
   }

   public void destroy() {
      this.shutdownExecutorsIfNeeded();
      if (this.accessor != null) {
         this.accessor.close();
      }

      super.destroy();
   }
}
