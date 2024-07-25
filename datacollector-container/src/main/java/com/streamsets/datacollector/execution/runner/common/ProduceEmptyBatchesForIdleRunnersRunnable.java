package com.streamsets.datacollector.execution.runner.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ProduceEmptyBatchesForIdleRunnersRunnable implements Runnable {
   private static final Logger LOG = LoggerFactory.getLogger(ProduceEmptyBatchesForIdleRunnersRunnable.class);
   private final ProductionPipelineRunner pipelineRunner;
   private final long idleTime;

   public ProduceEmptyBatchesForIdleRunnersRunnable(ProductionPipelineRunner pipelineRunner, long idleTime) {
      this.pipelineRunner = pipelineRunner;
      this.idleTime = idleTime;
   }

   public void run() {
      String originalName = Thread.currentThread().getName();
      Thread.currentThread().setName("Pipeline Idle Runner");

      try {
         this.pipelineRunner.produceEmptyBatchesForIdleRunners(this.idleTime);
      } catch (Exception var3) {
         LOG.error("Error when producing empty batch for idle runner: " + var3.toString(), var3);
      }

      Thread.currentThread().setName(originalName);
   }
}
