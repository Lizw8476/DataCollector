package com.streamsets.pipeline.stage.origin.pulsarmultithread;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BasePushSource;
import com.streamsets.pipeline.lib.pulsar.config.PulsarErrors;
import com.streamsets.pipeline.lib.pulsar.config.PulsarGroups;
import com.streamsets.pipeline.stage.origin.lib.BasicConfig;
import com.streamsets.pipeline.stage.origin.lib.MessageConfig;
import com.streamsets.pipeline.stage.origin.pulsar.PulsarSubscriptionType;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PulsarSourceMultiThread extends BasePushSource {
   private static final Logger LOG = LoggerFactory.getLogger(PulsarSourceMultiThread.class);
   private final BasicConfig basicConfig;
   private final MessageConfig messageConfig;
   private final PulsarSourceMultiThreadConfig pulsarConfig;
   private final int numberTasks;
   private final ExecutorService messageConsumerExecutor;
   private final List messageConsumersTasks;
   private final List messageConsumersFutures;
   public static final String MULTIPULSAR_CONFIG_PREFIX = "basicConfig";
   private boolean isPreview;
   private PushSource.Context context;
   private final boolean multipleThreadsSingleConsumer;
   private PulsarMessageConsumer sharedPulsarMessageConsumer = null;

   PulsarSourceMultiThread(BasicConfig basicConfig, MessageConfig messageConfig, PulsarSourceMultiThreadConfig pulsarConfig) {
      this.basicConfig = basicConfig;
      this.messageConfig = messageConfig;
      this.pulsarConfig = pulsarConfig;
      this.numberTasks = this.getNumberOfThreads();
      this.messageConsumerExecutor = Executors.newFixedThreadPool(this.getNumberOfThreads());
      this.messageConsumersTasks = new ArrayList(this.numberTasks);
      this.messageConsumersFutures = new ArrayList(this.numberTasks);
      this.multipleThreadsSingleConsumer = pulsarConfig.numberOfThreads > 1 && pulsarConfig.subscriptionType.equals(PulsarSubscriptionType.EXCLUSIVE);
   }

   public List init() {
      this.context = (PushSource.Context)this.getContext();
      this.isPreview = this.context.isPreview();
      List issues = super.init();
      this.basicConfig.init(this.context, PulsarGroups.PULSAR.name(), "basicConfig", issues);
      if (issues.isEmpty()) {
         issues.addAll(this.pulsarConfig.init(this.context));
      }

      if (issues.isEmpty()) {
         this.validateConsumerConfiguration(issues);
      }

      return issues;
   }

   private void validateConsumerConfiguration(List issues) {
      try {
         PulsarMessageConsumer pulsarMessageConsumer = new PulsarMessageConsumer(this.pulsarConfig, this.basicConfig.maxBatchSize, this.basicConfig.maxWaitTime);
         pulsarMessageConsumer.close();
      } catch (StageException var5) {
         ErrorCode errorCode = var5.getErrorCode();
         String pulsarConfiguration;
         switch ((PulsarErrors)errorCode) {
            case PULSAR_05:
               pulsarConfiguration = "pulsarConfig.topicsPattern";
               break;
            case PULSAR_06:
               pulsarConfiguration = "pulsarConfig.topicsList";
               break;
            case PULSAR_10:
               pulsarConfiguration = "pulsarConfig.originTopic";
               break;
            default:
               throw var5;
         }

         issues.add(this.context.createConfigIssue(PulsarGroups.PULSAR.name(), pulsarConfiguration, errorCode, var5.getParams()));
      }

   }

   public int getNumberOfThreads() {
      return this.pulsarConfig.numberOfThreads;
   }

   public void produce(Map lastOffsets, int maxBatchSize) {
      if (!this.isPreview && this.basicConfig.maxBatchSize > maxBatchSize) {
         this.context.reportError(PulsarErrors.PULSAR_30, new Object[]{maxBatchSize});
      }

      int batchSize = Math.min(maxBatchSize, this.basicConfig.maxBatchSize);

      try {
         this.produceInMultipleTasks(batchSize);
      } finally {
         this.pulsarConfig.destroy();
      }

   }

   private void produceInMultipleTasks(int batchSize) {
      try {
         if (this.multipleThreadsSingleConsumer) {
            LOG.info("Running with single consumer because of exclusive subscription type");
            this.sharedPulsarMessageConsumer = new PulsarMessageConsumer(this.pulsarConfig, this.basicConfig.maxBatchSize, this.basicConfig.maxWaitTime);
         } else {
            LOG.info("Running with multiple consumers");
         }

         this.initTasks(batchSize);
         this.submitTasks();
         this.waitTasksForCompletion();
      } finally {
         this.messageConsumerExecutor.shutdownNow();
         if (this.sharedPulsarMessageConsumer != null) {
            this.sharedPulsarMessageConsumer.close();
         }

      }

   }

   protected void initTasks(int batchSize) {
      for(int taskId = 0; taskId < this.numberTasks; ++taskId) {
         this.messageConsumersTasks.add(new PulsarConsumerRunnable(taskId, batchSize, this.pulsarConfig, this.basicConfig, this.messageConfig, this.context, this.sharedPulsarMessageConsumer));
      }

   }

   private void submitTasks() throws StageException {
      try {
         Iterator var1 = this.messageConsumersTasks.iterator();

         while(var1.hasNext()) {
            Callable task = (Callable)var1.next();
            this.messageConsumersFutures.add(this.messageConsumerExecutor.submit(task));
         }

      } catch (NullPointerException | RejectedExecutionException var3) {
         throw new StageException(PulsarErrors.PULSAR_31, new Object[]{var3});
      }
   }

   private void waitTasksForCompletion() throws StageException {
      int tasksDone = 0;
      int taskId = 0;
      boolean[] alreadyDone = new boolean[this.numberTasks];

      while(tasksDone < this.numberTasks && !this.context.isStopped() && !Thread.interrupted()) {
         try {
            if (!alreadyDone[taskId]) {
               ((Future)this.messageConsumersFutures.get(taskId)).get(200L, TimeUnit.MILLISECONDS);
               alreadyDone[taskId] = true;
               ++tasksDone;
            }
         } catch (CancellationException var11) {
            throw new StageException(PulsarErrors.PULSAR_32, new Object[]{var11});
         } catch (InterruptedException var12) {
            LOG.warn("The main thread has been interrupted. Exiting gracefully.");
            Thread.currentThread().interrupt();
         } catch (ExecutionException var13) {
            throw new StageException(PulsarErrors.PULSAR_33, new Object[]{var13.getCause()});
         } catch (TimeoutException var14) {
            LOG.trace("The wait for the Pulsar Task #{} has timed out", taskId);
         } finally {
            taskId = (taskId + 1) % this.numberTasks;
         }
      }

   }
}
