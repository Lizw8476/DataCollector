package com.streamsets.pipeline.lib.dirspooler.client;

import com.google.common.base.Throwables;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BasePushSource;
import com.streamsets.pipeline.lib.dirspooler.Errors;
import com.streamsets.pipeline.lib.dirspooler.client.accessor.ClientAccessor;
import com.streamsets.pipeline.lib.dirspooler.client.runnable.ReaderRunnable;
import com.streamsets.pipeline.lib.dirspooler.client.runnable.SpoolerRunnable;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SpoolerClientSource extends BasePushSource {
   private static final Logger LOG = LoggerFactory.getLogger(SpoolerClientSource.class);
   private SpoolerClient spoolerClient;
   private ClientAccessor accessor;
   private int numberOfThreads;
   private PostProcessingHandler postProcessingHandler;
   private final SpoolerClientSourceConfigBean configBean;
   private ScheduledExecutorService spoolerExecutorService;
   private ScheduledFuture spoolerFuture;
   private ExecutorService readerExecutorService;

   public SpoolerClientSource(SpoolerClientSourceConfigBean configBean) {
      this.configBean = configBean;
   }

   public SpoolerRunnable getSpoolerRunnable(int threadNumber, ClientAccessor accessor, SpoolerClient spoolerClient) {
      return new SpoolerRunnable(threadNumber, accessor, spoolerClient);
   }

   public ReaderRunnable getReaderRunnable(PushSource.Context context, ClientAccessor accessor, int batchSize, int threadNumber, SpoolerClient spoolerClient, PostProcessingHandler postProcessingHandler, SpoolerClientSourceConfigBean configBean) {
      return new ReaderRunnable(context, threadNumber, batchSize, accessor, spoolerClient, postProcessingHandler, configBean);
   }

   public int getNumberOfThreads() {
      return this.numberOfThreads;
   }

   protected List init() {
      List issues = super.init();
      this.numberOfThreads = this.configBean.getNumberOfThreads();
      if (issues.isEmpty()) {
         this.accessor = this.configBean.init(this.getContext(), issues);
      }

      if (issues.isEmpty()) {
         this.spoolerClient = new SpoolerClient((PushSource.Context)this.getContext(), this.configBean);
         this.spoolerClient.init();
      }

      if (issues.isEmpty()) {
         this.postProcessingHandler = new PostProcessingHandler((PushSource.Context)this.getContext(), this.accessor, this.configBean.getPostProcessingConfig(), this.configBean.getErrorConfigs());
      }

      return issues;
   }

   public void destroy() {
      this.shutdownExecutorsIfNeeded();
      if (this.spoolerClient != null) {
         this.spoolerClient.destroy();
      }

      super.destroy();
   }

   public void produce(Map lastSourceOffset, int maxBatchSize) throws StageException {
      int batchSize = Math.min(this.configBean.basicConfig.maxBatchSize, maxBatchSize);
      if (!((PushSource.Context)this.getContext()).isPreview() && this.configBean.basicConfig.maxBatchSize > maxBatchSize) {
         ((PushSource.Context)this.getContext()).reportError(Errors.SPOOLDIR_37, new Object[]{this.configBean.basicConfig.maxBatchSize, maxBatchSize});
      }

      this.spoolerClient.initOffset(lastSourceOffset);
      this.spoolerExecutorService = new SafeScheduledExecutorService(1, "Spooler Client Runner - ");
      SpoolerRunnable spoolerRunnable = this.getSpoolerRunnable(0, this.accessor, this.spoolerClient);
      this.spoolerFuture = this.spoolerExecutorService.scheduleAtFixedRate(spoolerRunnable, 0L, this.configBean.spoolingPeriod, TimeUnit.SECONDS);
      this.readerExecutorService = new SafeScheduledExecutorService(this.numberOfThreads, "Reader Client Runner - ");
      ExecutorCompletionService producerCompletionService = new ExecutorCompletionService(this.readerExecutorService);

      try {
         IntStream.range(0, this.numberOfThreads).forEach((threadNumber) -> {
            ReaderRunnable readerRunnable = this.getReaderRunnable((PushSource.Context)this.getContext(), this.accessor, batchSize, threadNumber, this.spoolerClient, this.postProcessingHandler, this.configBean);
            producerCompletionService.submit(readerRunnable, null);
         });

         for(int i = 0; i < this.getNumberOfThreads(); ++i) {
            try {
               producerCompletionService.take().get();
            } catch (ExecutionException var13) {
               LOG.error("ExecutionException when attempting to wait for all runnables to complete, after context was stopped: {}", var13.getMessage(), var13);
               Throwable rootCause = Throwables.getRootCause(var13);
               if (rootCause instanceof StageException) {
                  throw (StageException)rootCause;
               }

               throw new StageException(Errors.SPOOLDIR_35, new Object[]{rootCause});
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
      Optional.ofNullable(this.spoolerExecutorService).ifPresent((executor) -> {
         if (!executor.isTerminated()) {
            LOG.info("Shutting down spooler executor service");
            executor.shutdownNow();
         }

      });
      Optional.ofNullable(this.spoolerFuture).ifPresent((executor) -> {
         if (!executor.isDone()) {
            LOG.info("Shutting current spooler process");
            executor.cancel(true);
         }

      });
      Optional.ofNullable(this.readerExecutorService).ifPresent((executor) -> {
         if (!executor.isTerminated()) {
            LOG.info("Shutting down reader executor service");
            executor.shutdown();
         }

      });
   }
}
