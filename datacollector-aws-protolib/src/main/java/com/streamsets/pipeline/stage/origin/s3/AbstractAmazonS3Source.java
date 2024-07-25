package com.streamsets.pipeline.stage.origin.s3;

import com.google.common.base.Throwables;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Evolving;
import com.streamsets.pipeline.api.base.BasePushSource;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.stream.IntStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@LimitedPrivate
@Evolving
public abstract class AbstractAmazonS3Source extends BasePushSource {
   private static final Logger LOG = LoggerFactory.getLogger(AbstractAmazonS3Source.class);
   protected final S3ConfigBean s3ConfigBean;
   private S3Spooler spooler;
   private int numberOfThreads;
   private ExecutorService executorService;
   private AmazonS3Source amazonS3Source;

   public AbstractAmazonS3Source(S3ConfigBean s3ConfigBean) {
      this.s3ConfigBean = s3ConfigBean;
   }

   public int getNumberOfThreads() {
      return this.numberOfThreads;
   }

   protected List init() {
      List issues = super.init();
      this.amazonS3Source = new AmazonS3SourceImpl(this.s3ConfigBean);
      this.numberOfThreads = this.s3ConfigBean.numberOfThreads;
      this.s3ConfigBean.init(this.getContext(), issues);
      if (((PushSource.Context)this.getContext()).isPreview()) {
         this.s3ConfigBean.basicConfig.maxWaitTime = 1000;
      }

      if (issues.isEmpty()) {
         this.spooler = new S3Spooler((PushSource.Context)this.getContext(), this.s3ConfigBean);
         this.spooler.init();
      }

      return issues;
   }

   public void destroy() {
      this.s3ConfigBean.destroy();
      if (this.spooler != null) {
         this.spooler.destroy();
      }

      super.destroy();
   }

   public void produce(Map lastSourceOffset, int maxBatchSize) throws StageException {
      int batchSize = Math.min(this.s3ConfigBean.basicConfig.maxBatchSize, maxBatchSize);
      if (!((PushSource.Context)this.getContext()).isPreview() && this.s3ConfigBean.basicConfig.maxBatchSize > maxBatchSize) {
         ((PushSource.Context)this.getContext()).reportError(Errors.S3_SPOOLDIR_27, new Object[]{maxBatchSize});
      }

      this.amazonS3Source.handleOffset(lastSourceOffset, (PushSource.Context)this.getContext());
      this.executorService = new SafeScheduledExecutorService(this.numberOfThreads, "Amazon S3 Runner - ");
      ExecutorCompletionService completionService = new ExecutorCompletionService(this.executorService);

      try {
         IntStream.range(0, this.numberOfThreads).forEach((threadNumber) -> {
            AmazonS3Runnable runnable = this.getAmazonS3Runnable(batchSize, threadNumber);
            completionService.submit(runnable, null);
         });

         for(int i = 0; i < this.getNumberOfThreads(); ++i) {
            try {
               completionService.take().get();
            } catch (ExecutionException var12) {
               LOG.error("ExecutionException when attempting to wait for all runnables to complete, after context was stopped: {}", var12.getMessage(), var12);
               Throwable rootCause = Throwables.getRootCause(var12);
               if (rootCause instanceof StageException) {
                  throw (StageException)rootCause;
               }

               throw new StageException(Errors.S3_SPOOLDIR_26, new Object[]{rootCause});
            } catch (InterruptedException var13) {
               LOG.error("InterruptedException when attempting to wait for all runnables to complete, after context was stopped: {}", var13.getMessage(), var13);
               Thread.currentThread().interrupt();
            }
         }
      } finally {
         this.shutdownExecutorIfNeeded();
      }

   }

   private void shutdownExecutorIfNeeded() {
      Optional.ofNullable(this.executorService).ifPresent((executor) -> {
         if (!executor.isTerminated()) {
            LOG.info("Shutting down executor service");
            executor.shutdown();
         }

      });
   }

   private AmazonS3Runnable getAmazonS3Runnable(int batchSize, int threadNumber) {
      return (new AmazonS3RunnableBuilder()).s3ConfigBean(this.s3ConfigBean).context((PushSource.Context)this.getContext()).batchSize(batchSize).spooler(this.spooler).amazonS3Source(this.amazonS3Source).threadNumber(threadNumber).build();
   }
}
