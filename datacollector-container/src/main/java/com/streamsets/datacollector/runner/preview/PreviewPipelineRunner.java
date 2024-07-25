package com.streamsets.datacollector.runner.preview;

import com.codahale.metrics.ExponentiallyDecayingReservoir;
import com.codahale.metrics.Histogram;
import com.codahale.metrics.MetricRegistry;
import com.codahale.metrics.Timer;
import com.google.common.base.Preconditions;
import com.google.common.base.Throwables;
import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.creation.PipelineConfigBean;
import com.streamsets.datacollector.el.JobEL;
import com.streamsets.datacollector.el.PipelineEL;
import com.streamsets.datacollector.event.json.MetricRegistryJson;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.metrics.MetricsConfigurator;
import com.streamsets.datacollector.runner.BatchContextImpl;
import com.streamsets.datacollector.runner.BatchImpl;
import com.streamsets.datacollector.runner.BatchListener;
import com.streamsets.datacollector.runner.BatchTimeCorrector;
import com.streamsets.datacollector.runner.ErrorSink;
import com.streamsets.datacollector.runner.EventSink;
import com.streamsets.datacollector.runner.FullPipeBatch;
import com.streamsets.datacollector.runner.MultiplexerPipe;
import com.streamsets.datacollector.runner.Observer;
import com.streamsets.datacollector.runner.ObserverPipe;
import com.streamsets.datacollector.runner.PipeContext;
import com.streamsets.datacollector.runner.PipeRunner;
import com.streamsets.datacollector.runner.PipelineRunner;
import com.streamsets.datacollector.runner.PipelineRuntimeException;
import com.streamsets.datacollector.runner.ProcessedSink;
import com.streamsets.datacollector.runner.PushSourceContextDelegate;
import com.streamsets.datacollector.runner.RunnerPool;
import com.streamsets.datacollector.runner.RuntimeStats;
import com.streamsets.datacollector.runner.SourceOffsetTracker;
import com.streamsets.datacollector.runner.SourcePipe;
import com.streamsets.datacollector.runner.SourceResponseSinkImpl;
import com.streamsets.datacollector.runner.StageContext;
import com.streamsets.datacollector.runner.StageOutput;
import com.streamsets.datacollector.runner.StagePipe;
import com.streamsets.datacollector.runner.StageRuntime;
import com.streamsets.datacollector.runner.production.BadRecordsHandler;
import com.streamsets.datacollector.runner.production.ReportErrorDelegate;
import com.streamsets.datacollector.runner.production.StatsAggregationHandler;
import com.streamsets.datacollector.util.ValidationUtil;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageType;
import com.streamsets.pipeline.api.impl.ErrorMessage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PreviewPipelineRunner implements PipelineRunner, PushSourceContextDelegate, ReportErrorDelegate {
   private static final Logger LOG = LoggerFactory.getLogger(PreviewPipelineRunner.class);
   private final BuildInfo buildInfo;
   private final RuntimeInfo runtimeInfo;
   private final SourceOffsetTracker offsetTracker;
   private final int batchSize;
   private final int batches;
   private final boolean skipTargets;
   private final boolean skipLifecycleEvents;
   private final boolean testOrigin;
   private final MetricRegistry metrics;
   private final List batchesOutput;
   private final String name;
   private final String rev;
   private final Timer processingTimer;
   private final Map reportedErrors;
   private volatile Throwable exceptionFromExecution = null;
   private SourcePipe originPipe;
   private List pipes;
   private RunnerPool runnerPool;
   private BadRecordsHandler badRecordsHandler;
   private StatsAggregationHandler statsAggregationHandler;
   private Map stagesToSkip;
   private AtomicInteger batchesProcessed;
   private PipelineConfiguration pipelineConfiguration;

   public PreviewPipelineRunner(String name, String rev, BuildInfo buildInfo, RuntimeInfo runtimeInfo, SourceOffsetTracker offsetTracker, int batchSize, int batches, boolean skipTargets, boolean skipLifecycleEvents, boolean testOrigin) {
      this.name = name;
      this.rev = rev;
      this.buildInfo = buildInfo;
      this.runtimeInfo = runtimeInfo;
      this.offsetTracker = offsetTracker;
      this.batchSize = batchSize;
      this.batches = batches;
      this.skipTargets = skipTargets;
      this.skipLifecycleEvents = skipLifecycleEvents;
      this.testOrigin = testOrigin;
      this.metrics = new MetricRegistry();
      this.processingTimer = MetricsConfigurator.createTimer(this.metrics, "pipeline.batchProcessing", name, rev);
      this.batchesOutput = Collections.synchronizedList(new ArrayList());
      this.reportedErrors = new HashMap();
   }

   public MetricRegistryJson getMetricRegistryJson() {
      return null;
   }

   public void errorNotification(SourcePipe originPipe, List pipes, Throwable throwable) {
   }

   public BuildInfo getBuildInfo() {
      return this.buildInfo;
   }

   public RuntimeInfo getRuntimeInfo() {
      return this.runtimeInfo;
   }

   public boolean isPreview() {
      return true;
   }

   public MetricRegistry getMetrics() {
      return this.metrics;
   }

   public void runLifecycleEvent(Record eventRecord, StageRuntime stageRuntime) throws StageException {
      if (!this.skipLifecycleEvents) {
         Batch batch = new BatchImpl(stageRuntime.getConfiguration().getInstanceName(), "", "", ImmutableList.of(eventRecord));
         Preconditions.checkArgument(stageRuntime.getDefinition().getType().isOneOf(new StageType[]{StageType.EXECUTOR, StageType.TARGET}), "Invalid lifecycle event stage type: " + stageRuntime.getDefinition().getType());
         stageRuntime.execute(null, 1000, batch, null, new ErrorSink(), new EventSink(), new ProcessedSink(), new SourceResponseSinkImpl());
      }
   }

   public void run(SourcePipe originPipe, List pipes, BadRecordsHandler badRecordsHandler, StatsAggregationHandler statsAggregationHandler) throws StageException, PipelineRuntimeException {
      this.run(originPipe, pipes, badRecordsHandler, Collections.emptyList(), statsAggregationHandler);
   }

   public void run(SourcePipe originPipe, List pipes, BadRecordsHandler badRecordsHandler, List stageOutputsToOverride, StatsAggregationHandler statsAggregationHandler) throws StageException, PipelineRuntimeException {
      this.originPipe = originPipe;
      this.pipes = pipes;
      this.badRecordsHandler = badRecordsHandler;
      this.statsAggregationHandler = statsAggregationHandler;
      this.runnerPool = new RunnerPool(pipes, new RuntimeStats(), new Histogram(new ExponentiallyDecayingReservoir()));
      this.batchesProcessed = new AtomicInteger(0);
      this.stagesToSkip = new HashMap();
      Iterator var6 = stageOutputsToOverride.iterator();

      while(var6.hasNext()) {
         StageOutput stageOutput = (StageOutput)var6.next();
         this.stagesToSkip.put(stageOutput.getInstanceName(), stageOutput);
      }

      if (originPipe.getStage().getStage() instanceof PushSource) {
         this.runPushSource();
      } else {
         this.runPollSource();
      }

   }

   private void runPushSource() throws StageException, PipelineRuntimeException {
      this.originPipe.getStage().setPushSourceContextDelegate(this);
      if (this.stagesToSkip.containsKey(this.originPipe.getStage().getInfo().getInstanceName())) {
         this.runPollSource();
      } else {
         this.originPipe.process(this.offsetTracker.getOffsets(), this.batchSize, this);
      }

      if (this.exceptionFromExecution != null) {
         Throwables.propagateIfInstanceOf(this.exceptionFromExecution, StageException.class);
         Throwables.propagateIfInstanceOf(this.exceptionFromExecution, PipelineRuntimeException.class);
         Throwables.propagate(this.exceptionFromExecution);
      }

   }

   public BatchContext startBatch(BatchTimeCorrector batchTimeCorrector) {
      FullPipeBatch pipeBatch = new FullPipeBatch(null, null, this.batchSize, true);
      BatchContextImpl batchContext = new BatchContextImpl(pipeBatch, this.originPipe.getStage().getDefinition().getRecordsByRef(), new BatchTimeCorrector());
      this.originPipe.prepareBatchContext(batchContext);
      PipelineEL.setConstantsInContext(this.pipelineConfiguration, this.originPipe.getStage().getContext().getUserContext(), System.currentTimeMillis());
      JobEL.setConstantsInContext(null);
      return batchContext;
   }

   public boolean processBatch(BatchContext batchCtx, String entityName, String entityOffset) {
      BatchContextImpl batchContext = (BatchContextImpl)batchCtx;

      boolean var6;
      try {
         batchContext.ensureState();
         this.originPipe.finishBatchContext(batchContext);
         this.runSourceLessBatch(batchContext.getStartTime(), batchContext.getPipeBatch(), entityName, entityOffset);
         if (this.batchesProcessed.get() >= this.batches) {
            ((StageContext)this.originPipe.getStage().getContext()).setStop(true);
         }

         boolean var15 = true;
         return var15;
      } catch (Throwable var13) {
         Throwable e = var13;
         LOG.error("Error while executing preview", var13);
         synchronized(this) {
            if (this.exceptionFromExecution == null) {
               this.exceptionFromExecution = e;
            }
         }

         ((StageContext)this.originPipe.getStage().getContext()).setStop(true);
         var6 = false;
      } finally {
         batchContext.setProcessed(true);
         PipelineEL.unsetConstantsInContext();
         JobEL.unsetConstantsInContext();
      }

      return var6;
   }

   public void commitOffset(String entityName, String entityOffset) {
   }

   private void runPollSource() throws StageException, PipelineRuntimeException {
      FullPipeBatch pipeBatch;
      long start;
      for(; this.batchesProcessed.get() < this.batches; this.runSourceLessBatch(start, pipeBatch, "$com.streamsets.datacollector.pollsource.offset$", pipeBatch.getNewOffset())) {
         pipeBatch = new FullPipeBatch("$com.streamsets.datacollector.pollsource.offset$", (String)this.offsetTracker.getOffsets().get("$com.streamsets.datacollector.pollsource.offset$"), this.batchSize, true);
         start = System.currentTimeMillis();
         StageOutput originOutput = (StageOutput)this.stagesToSkip.get(this.originPipe.getStage().getInfo().getInstanceName());
         if (originOutput == null) {
            this.originPipe.process(pipeBatch);
         } else {
            pipeBatch.overrideStageOutput(this.originPipe, originOutput);
         }
      }

   }

   private void runSourceLessBatch(long start, FullPipeBatch pipeBatch, String offsetEntity, String newOffset) throws StageException, PipelineRuntimeException {
      PipeRunner pipeRunner = null;

      try {
         pipeRunner = (PipeRunner)this.runnerPool.getRunner();
         pipeRunner.executeBatch(offsetEntity, newOffset, start, (pipe) -> {
            StageOutput stageOutput = (StageOutput)this.stagesToSkip.get(pipe.getStage().getInfo().getInstanceName());
            if (stageOutput != null && !(pipe instanceof ObserverPipe) && !(pipe instanceof MultiplexerPipe)) {
               if (pipe instanceof StagePipe) {
                  pipeBatch.overrideStageOutput((StagePipe)pipe, stageOutput);
               }
            } else if (this.skipTargets && pipe.getStage().getDefinition().getType().isOneOf(new StageType[]{StageType.TARGET, StageType.EXECUTOR})) {
               pipeBatch.skipStage(pipe);
            } else {
               pipe.process(pipeBatch);
            }

         });
      } finally {
         if (pipeRunner != null) {
            this.runnerPool.returnRunner(pipeRunner);
         }

      }

      this.offsetTracker.commitOffset(offsetEntity, newOffset);
      this.processingTimer.update(System.currentTimeMillis() - start, TimeUnit.MILLISECONDS);
      List stageOutputs = pipeBatch.getSnapshotsOfAllStagesOutput();
      if (ValidationUtil.isSnapshotOutputUsable(stageOutputs)) {
         this.batchesOutput.add(this.addReportedErrorsIfNeeded(pipeBatch.getSnapshotsOfAllStagesOutput()));
         this.batchesProcessed.incrementAndGet();
      }

   }

   private List addReportedErrorsIfNeeded(List<StageOutput> snapshotsOfAllStagesOutput) {
      synchronized(this.reportedErrors) {
         if (this.reportedErrors.isEmpty()) {
            return snapshotsOfAllStagesOutput;
         } else {
            List var3;
            try {
               var3 = (List)snapshotsOfAllStagesOutput.stream().map((so) -> {
                  return new StageOutput(so.getInstanceName(), so.getOutput(), so.getErrorRecords(), (List)this.reportedErrors.get(so.getInstanceName()), so.getEventRecords());
               }).collect(Collectors.toList());
            } finally {
               this.reportedErrors.clear();
            }

            return var3;
         }
      }
   }

   public void destroy(SourcePipe originPipe, List pipeRunners, BadRecordsHandler badRecordsHandler, StatsAggregationHandler statsAggregationHandler) throws StageException, PipelineRuntimeException {
      ((StageContext)originPipe.getStage().getContext()).setStop(true);
      if (this.runnerPool != null) {
         try {
            this.runnerPool.destroy();
         } catch (PipelineRuntimeException var11) {
            LOG.warn(var11.getMessage());
         }
      }

      long start = System.currentTimeMillis();
      FullPipeBatch originBatch = new FullPipeBatch(null, null, this.batchSize, false);
      originBatch.skipStage(originPipe);
      originPipe.destroy(originBatch);
      Iterator var8 = pipeRunners.iterator();

      while(var8.hasNext()) {
         PipeRunner pipeRunner = (PipeRunner)var8.next();
         FullPipeBatch pipeBatch = new FullPipeBatch(null, null, this.batchSize, true);
         pipeBatch.skipStage(originPipe);
         pipeRunner.executeBatch(null, null, start, (p) -> {
            if (p instanceof StagePipe) {
               pipeBatch.startStage((StagePipe)p);
            }

            p.destroy(pipeBatch);
         });
      }

   }

   public List getBatchesOutput() {
      return this.batchesOutput;
   }

   public void setObserver(Observer observer) {
   }

   public void registerListener(BatchListener batchListener) {
   }

   public void setRuntimeConfiguration(PipeContext pipeContext, PipelineConfiguration pipelineConfiguration, PipelineConfigBean pipelineConfigBean) {
      this.pipelineConfiguration = pipelineConfiguration;
   }

   public void reportError(String stage, ErrorMessage errorMessage) {
      synchronized(this.reportedErrors) {
         ((List)this.reportedErrors.computeIfAbsent(stage, (x) -> {
            return new LinkedList();
         })).add(errorMessage);
      }
   }

   public void setFinished(boolean resetOffset) {
      LOG.info("PreviewPipelineRunner: setFinished({}) was called and ignored.", resetOffset);
   }
}
