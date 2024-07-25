package com.streamsets.datacollector.execution.runner.common;

import com.streamsets.datacollector.el.JobEL;
import com.streamsets.datacollector.el.PipelineEL;
import com.streamsets.datacollector.execution.PipelineStatus;
import com.streamsets.datacollector.execution.runner.standalone.StandaloneRunner;
import com.streamsets.datacollector.store.PipelineInfo;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Future;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ProductionPipelineRunnable implements Runnable {
   private static final Logger LOG = LoggerFactory.getLogger(ProductionPipelineRunnable.class);
   public static final String RUNNABLE_NAME = "ProductionPipelineRunnable";
   private final StandaloneRunner runner;
   private final ProductionPipeline pipeline;
   private final String name;
   private final String rev;
   private volatile Thread runningThread;
   private volatile boolean nodeProcessShutdown;
   private final List relatedTasks;
   private volatile boolean isStopped = false;
   private final CountDownLatch countDownLatch;

   public ProductionPipelineRunnable(ThreadHealthReporter threadHealthReporter, StandaloneRunner runner, ProductionPipeline pipeline, String name, String rev, List relatedTasks) {
      this.runner = runner;
      this.pipeline = pipeline;
      this.rev = rev;
      this.name = name;
      this.relatedTasks = relatedTasks;
      this.pipeline.setThreadHealthReporter(threadHealthReporter);
      this.countDownLatch = new CountDownLatch(1);
   }

   public void run() {
      if (this.isStopped) {
         throw new IllegalStateException(Utils.format("Pipeline is stopped, cannot start the pipeline '{}::{}'", new Object[]{this.name, this.rev}));
      } else {
         String originalThreadName = Thread.currentThread().getName();

         try {
            PipelineInfo info = this.pipeline.getPipelineConf().getInfo();
            if (info != null) {
               Thread.currentThread().setName(Utils.format("{}-{}-{}", new Object[]{"ProductionPipelineRunnable", info.getPipelineId(), info.getTitle()}));
            } else {
               Thread.currentThread().setName(Utils.format("{}-UNKNOWN_ID-{}", new Object[]{"ProductionPipelineRunnable", this.name}));
            }

            try {
               this.runningThread = Thread.currentThread();
               this.pipeline.run();
            } catch (Exception var14) {
               if (!this.pipeline.wasStopped()) {
                  LOG.error("An exception occurred while running the pipeline, {}", var14.toString(), var14);
               }
            } catch (Error var15) {
               LOG.error("A JVM error occurred while running the pipeline, {}", var15.toString(), var15);
               throw var15;
            } finally {
               this.runningThread = null;
               this.cancelTask();
            }
         } finally {
            PipelineEL.unsetConstantsInContext();
            JobEL.unsetConstantsInContext();
            this.postStop();
            this.countDownLatch.countDown();
            Thread.currentThread().setName(originalThreadName);
         }

      }
   }

   public void stop(boolean nodeProcessShutdown) throws PipelineException {
      this.isStopped = true;
      this.nodeProcessShutdown = nodeProcessShutdown;
      this.pipeline.stop();

      try {
         this.countDownLatch.await();
      } catch (InterruptedException var3) {
         LOG.info("Thread interrupted: {}", var3.toString(), var3);
      }

      LOG.info("Pipeline is in terminal state");
   }

   public void forceQuit() {
      synchronized(this.relatedTasks) {
         if (this.runningThread != null) {
            this.runningThread.interrupt();
            this.runningThread = null;
            this.cancelTask();
            this.postStop();
         }
      }

      this.countDownLatch.countDown();
   }

   private void cancelTask() {
      Iterator var1 = this.relatedTasks.iterator();

      while(var1.hasNext()) {
         Future task = (Future)var1.next();
         LOG.debug("Cancelling task " + task);
         task.cancel(true);
      }

   }

   private void postStop() {
      Thread.currentThread().setName(Thread.currentThread().getName());
      if (this.pipeline.wasStopped() && !this.pipeline.isExecutionFailed()) {
         try {
            Map offset = this.pipeline.getCommittedOffsets();
            String offsetStatus = "";
            if (!offset.isEmpty()) {
               if (offset.size() == 1 && offset.containsKey("$com.streamsets.datacollector.pollsource.offset$")) {
                  offsetStatus = Utils.format("The last committed source offset is '{}'.", new Object[]{offset.get("$com.streamsets.datacollector.pollsource.offset$")});
               } else {
                  offsetStatus = Utils.format("The last committed source offset is {}.", new Object[]{offset});
               }
            }

            if (this.nodeProcessShutdown) {
               LOG.info("Changing state of pipeline '{}', '{}' to '{}'", new Object[]{this.name, this.rev, PipelineStatus.DISCONNECTED});
               this.pipeline.getStatusListener().stateChanged(PipelineStatus.DISCONNECTED, "The pipeline was stopped because the node process was shutdown. " + offsetStatus, null);
            } else {
               LOG.info("Changing state of pipeline '{}', '{}' to '{}'", new Object[]{this.name, this.rev, PipelineStatus.STOPPED});
               this.pipeline.getStatusListener().stateChanged(PipelineStatus.STOPPED, "The pipeline was stopped. " + offsetStatus, null);
            }
         } catch (PipelineException var3) {
            LOG.error("An exception occurred while trying to transition pipeline state, {}", var3.toString(), var3);
         }
      }

   }

   public String getRev() {
      return this.rev;
   }

   public String getName() {
      return this.name;
   }

   public boolean isStopped() {
      return this.isStopped;
   }
}
