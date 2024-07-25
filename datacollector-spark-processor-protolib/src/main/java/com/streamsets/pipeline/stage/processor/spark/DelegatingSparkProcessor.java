package com.streamsets.pipeline.stage.processor.spark;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.stage.processor.spark.cluster.ClusterExecutorSparkProcessor;
import java.util.List;
import java.util.concurrent.Semaphore;

public class DelegatingSparkProcessor extends SingleLaneProcessor {
   private SingleLaneProcessor underlyingProcessor;
   private final SparkProcessorConfigBean conf;
   private final Semaphore initedSema;

   public DelegatingSparkProcessor(SparkProcessorConfigBean conf, Semaphore initedSema) {
      this.conf = conf;
      this.initedSema = initedSema;
   }

   public List init() {
      List issues = super.init();
      if (!((Processor.Context)this.getContext()).isPreview() && ((Processor.Context)this.getContext()).getExecutionMode() != ExecutionMode.STANDALONE) {
         this.underlyingProcessor = new ClusterExecutorSparkProcessor();
      } else {
         this.underlyingProcessor = new StandaloneSparkProcessor(this.conf);
      }

      issues.addAll(this.underlyingProcessor.init(this.getInfo(), (Processor.Context)this.getContext()));
      this.initedSema.release();
      return issues;
   }

   public void process(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker singleLaneBatchMaker) throws StageException {
      this.underlyingProcessor.process(batch, singleLaneBatchMaker);
   }

   @VisibleForTesting
   Processor getUnderlyingProcessor() {
      return this.underlyingProcessor;
   }

   public void destroy() {
      this.underlyingProcessor.destroy();
   }
}
