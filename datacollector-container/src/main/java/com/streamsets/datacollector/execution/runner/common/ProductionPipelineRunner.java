package com.streamsets.datacollector.execution.runner.common;

import com.codahale.metrics.Counter;
import com.codahale.metrics.Histogram;
import com.codahale.metrics.Meter;
import com.codahale.metrics.MetricRegistry;
import com.codahale.metrics.Timer;
import com.google.common.base.Preconditions;
import com.google.common.base.Throwables;
import com.google.common.collect.EvictingQueue;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.google.common.util.concurrent.RateLimiter;
import com.streamsets.datacollector.bundles.SupportBundleManager;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.creation.PipelineConfigBean;
import com.streamsets.datacollector.el.JobEL;
import com.streamsets.datacollector.el.PipelineEL;
import com.streamsets.datacollector.event.json.HistogramJson;
import com.streamsets.datacollector.event.json.MeterJson;
import com.streamsets.datacollector.event.json.MetricRegistryJson;
import com.streamsets.datacollector.execution.SnapshotInfo;
import com.streamsets.datacollector.execution.SnapshotStore;
import com.streamsets.datacollector.json.ObjectMapperFactory;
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
import com.streamsets.datacollector.runner.Observer;
import com.streamsets.datacollector.runner.Pipe;
import com.streamsets.datacollector.runner.PipeContext;
import com.streamsets.datacollector.runner.PipeRunner;
import com.streamsets.datacollector.runner.PipelineRunner;
import com.streamsets.datacollector.runner.PipelineRuntimeException;
import com.streamsets.datacollector.runner.ProcessedSink;
import com.streamsets.datacollector.runner.PushSourceContextDelegate;
import com.streamsets.datacollector.runner.RunnerPool;
import com.streamsets.datacollector.runner.SourceOffsetTracker;
import com.streamsets.datacollector.runner.SourcePipe;
import com.streamsets.datacollector.runner.SourceResponseSinkImpl;
import com.streamsets.datacollector.runner.StageContext;
import com.streamsets.datacollector.runner.StagePipe;
import com.streamsets.datacollector.runner.StageRuntime;
import com.streamsets.datacollector.runner.production.BadRecordsHandler;
import com.streamsets.datacollector.runner.production.PipelineErrorNotificationRequest;
import com.streamsets.datacollector.runner.production.ReportErrorDelegate;
import com.streamsets.datacollector.runner.production.StatsAggregationHandler;
import com.streamsets.datacollector.usagestats.StatsCollector;
import com.streamsets.datacollector.util.AggregatorUtil;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.datacollector.util.ValidationUtil;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.DeliveryGuarantee;
import com.streamsets.pipeline.api.ErrorListener;
import com.streamsets.pipeline.api.OffsetCommitTrigger;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageType;
import com.streamsets.pipeline.api.impl.ErrorMessage;
import com.streamsets.pipeline.api.impl.Utils;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;
import javax.inject.Inject;
import javax.inject.Named;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ProductionPipelineRunner implements PipelineRunner, PushSourceContextDelegate, ReportErrorDelegate {
   private static final Logger LOG = LoggerFactory.getLogger(ProductionPipelineRunner.class);
   private final BuildInfo buildInfo;
   private final RuntimeInfo runtimeInfo;
   private final Configuration configuration;
   private final MetricRegistry metrics;
   private SourceOffsetTracker offsetTracker;
   private final SnapshotStore snapshotStore;
   private DeliveryGuarantee deliveryGuarantee;
   private final String pipelineName;
   private final String revision;
   private final SupportBundleManager supportBundleManager;
   private final List errorListeners;
   private final StatsCollector statsCollector;
   private SourcePipe originPipe;
   private List pipes;
   private RunnerPool runnerPool;
   private BadRecordsHandler badRecordsHandler;
   private StatsAggregationHandler statsAggregationHandler;
   private final Timer batchProcessingTimer;
   private final Meter batchCountMeter;
   private final Counter batchCountCounter;
   private final Histogram batchInputRecordsHistogram;
   private final Histogram batchOutputRecordsHistogram;
   private final Histogram batchErrorRecordsHistogram;
   private final Histogram batchErrorsHistogram;
   private final Meter batchInputRecordsMeter;
   private final Meter batchOutputRecordsMeter;
   private final Meter batchErrorRecordsMeter;
   private final Meter batchErrorMessagesMeter;
   private final Counter batchInputRecordsCounter;
   private final Counter batchOutputRecordsCounter;
   private final Counter batchErrorRecordsCounter;
   private final Counter batchErrorMessagesCounter;
   private final Histogram runnersHistogram;
   private MetricRegistryJson metricRegistryJson;
   private Long rateLimit;
   private RateLimiter rateLimiter;
   private volatile boolean stop = false;
   private volatile boolean finished = false;
   private volatile boolean running = false;
   private volatile int batchesToCapture = 0;
   private volatile boolean resetOffset = false;
   private volatile String snapshotName;
   private volatile int snapshotBatchSize;
   private volatile Throwable exceptionFromExecution = null;
   private final Map stageToErrorRecordsMap;
   private final Map stageToErrorMessagesMap;
   private BlockingQueue observeRequests;
   private Observer observer;
   private BlockingQueue statsAggregatorRequests;
   private final List batchListenerList = new CopyOnWriteArrayList();
   private ThreadHealthReporter threadHealthReporter;
   private final List capturedBatches = new ArrayList();
   private PipeContext pipeContext = null;
   private PipelineConfigBean pipelineConfigBean = null;
   private PipelineConfiguration pipelineConfiguration = null;
   private Lock destroyLock = new ReentrantLock();
   private long pipelineStartTime;
   private Map parameters;

   @Inject
   public ProductionPipelineRunner(@Named("name") String pipelineName, @Named("rev") String revision, SupportBundleManager supportBundleManager, Configuration configuration, BuildInfo buildInfo, RuntimeInfo runtimeInfo, MetricRegistry metrics, SnapshotStore snapshotStore, ThreadHealthReporter threadHealthReporter, StatsCollector statsCollector) {
      this.buildInfo = buildInfo;
      this.runtimeInfo = runtimeInfo;
      this.configuration = configuration;
      this.metrics = metrics;
      this.threadHealthReporter = threadHealthReporter;
      this.snapshotStore = snapshotStore;
      this.pipelineName = pipelineName;
      this.revision = revision;
      this.supportBundleManager = supportBundleManager;
      this.stageToErrorRecordsMap = new HashMap();
      this.stageToErrorMessagesMap = new HashMap();
      this.errorListeners = new ArrayList();
      this.statsCollector = statsCollector;
      MetricsConfigurator.registerPipeline(pipelineName, revision);
      this.batchProcessingTimer = MetricsConfigurator.createTimer(metrics, "pipeline.batchProcessing", pipelineName, revision);
      this.batchCountMeter = MetricsConfigurator.createMeter(metrics, "pipeline.batchCount", pipelineName, revision);
      this.batchCountCounter = MetricsConfigurator.createCounter(metrics, "pipeline.batchCount", pipelineName, revision);
      this.batchInputRecordsHistogram = MetricsConfigurator.createHistogram5Min(metrics, "pipeline.inputRecordsPerBatch", pipelineName, revision);
      this.batchOutputRecordsHistogram = MetricsConfigurator.createHistogram5Min(metrics, "pipeline.outputRecordsPerBatch", pipelineName, revision);
      this.batchErrorRecordsHistogram = MetricsConfigurator.createHistogram5Min(metrics, "pipeline.errorRecordsPerBatch", pipelineName, revision);
      this.batchErrorsHistogram = MetricsConfigurator.createHistogram5Min(metrics, "pipeline.errorsPerBatch", pipelineName, revision);
      this.batchInputRecordsMeter = MetricsConfigurator.createMeter(metrics, "pipeline.batchInputRecords", pipelineName, revision);
      this.batchOutputRecordsMeter = MetricsConfigurator.createMeter(metrics, "pipeline.batchOutputRecords", pipelineName, revision);
      this.batchErrorRecordsMeter = MetricsConfigurator.createMeter(metrics, "pipeline.batchErrorRecords", pipelineName, revision);
      this.batchErrorMessagesMeter = MetricsConfigurator.createMeter(metrics, "pipeline.batchErrorMessages", pipelineName, revision);
      this.batchInputRecordsCounter = MetricsConfigurator.createCounter(metrics, "pipeline.batchInputRecords", pipelineName, revision);
      this.batchOutputRecordsCounter = MetricsConfigurator.createCounter(metrics, "pipeline.batchOutputRecords", pipelineName, revision);
      this.batchErrorRecordsCounter = MetricsConfigurator.createCounter(metrics, "pipeline.batchErrorRecords", pipelineName, revision);
      this.batchErrorMessagesCounter = MetricsConfigurator.createCounter(metrics, "pipeline.batchErrorMessages", pipelineName, revision);
      this.runnersHistogram = MetricsConfigurator.createHistogram5Min(metrics, "pipeline.runners", pipelineName, revision);
   }

   public void setObserveRequests(BlockingQueue observeRequests) {
      this.observeRequests = observeRequests;
   }

   public void setStatsAggregatorRequests(BlockingQueue statsAggregatorRequests) {
      this.statsAggregatorRequests = statsAggregatorRequests;
   }

   public void addErrorListeners(List errorListeners) {
      LOG.info("Adding error listeners" + errorListeners.size());
      this.errorListeners.addAll(errorListeners);
   }

   public void updateMetrics(MetricRegistryJson metricRegistryJson) {
      this.metricRegistryJson = metricRegistryJson;
      HistogramJson inputHistogramJson = (HistogramJson)metricRegistryJson.getHistograms().get("pipeline.inputRecordsPerBatch.histogramM5");
      this.batchInputRecordsHistogram.update(inputHistogramJson.getCount());
      HistogramJson outputHistogramJson = (HistogramJson)metricRegistryJson.getHistograms().get("pipeline.outputRecordsPerBatch.histogramM5");
      this.batchOutputRecordsHistogram.update(outputHistogramJson.getCount());
      HistogramJson errorHistogramJson = (HistogramJson)metricRegistryJson.getHistograms().get("pipeline.errorRecordsPerBatch.histogramM5");
      this.batchErrorRecordsHistogram.update(errorHistogramJson.getCount());
      HistogramJson errorPerBatchHistogramJson = (HistogramJson)metricRegistryJson.getHistograms().get("pipeline.errorsPerBatch.histogramM5");
      this.batchErrorsHistogram.update(errorPerBatchHistogramJson.getCount());
      MeterJson batchInputRecords = (MeterJson)metricRegistryJson.getMeters().get("pipeline.batchInputRecords.meter");
      this.batchInputRecordsMeter.mark(batchInputRecords.getCount());
      this.batchInputRecordsCounter.inc(batchInputRecords.getCount());
      MeterJson batchOutputRecords = (MeterJson)metricRegistryJson.getMeters().get("pipeline.batchOutputRecords.meter");
      this.batchOutputRecordsMeter.mark(batchOutputRecords.getCount());
      this.batchOutputRecordsCounter.inc(batchOutputRecords.getCount());
      MeterJson batchErrorRecords = (MeterJson)metricRegistryJson.getMeters().get("pipeline.batchErrorRecords.meter");
      this.batchErrorRecordsMeter.mark(batchErrorRecords.getCount());
      this.batchErrorRecordsCounter.inc(batchErrorRecords.getCount());
      MeterJson batchErrorMessagesRecords = (MeterJson)metricRegistryJson.getMeters().get("pipeline.batchErrorMessages.meter");
      this.batchErrorMessagesMeter.mark(batchErrorMessagesRecords.getCount());
      this.batchErrorMessagesCounter.inc(batchErrorMessagesRecords.getCount());
      HistogramJson runnersJson = (HistogramJson)metricRegistryJson.getHistograms().get("pipeline.runners.histogramM5");
      this.runnersHistogram.update(runnersJson.getCount());
   }

   public MetricRegistryJson getMetricRegistryJson() {
      return this.metricRegistryJson;
   }

   public void setDeliveryGuarantee(DeliveryGuarantee deliveryGuarantee) {
      this.deliveryGuarantee = deliveryGuarantee;
   }

   public void setRateLimit(Long rateLimit) {
      this.rateLimit = rateLimit;
      this.rateLimiter = RateLimiter.create(rateLimit.doubleValue());
   }

   public void setOffsetTracker(SourceOffsetTracker offsetTracker) {
      this.offsetTracker = offsetTracker;
   }

   public void setPipelineStartTime(long pipelineStartTime) {
      this.pipelineStartTime = pipelineStartTime;
   }

   public void setParameters(Map parameters) {
      this.parameters = parameters;
   }

   public void setThreadHealthReporter(ThreadHealthReporter threadHealthReporter) {
      this.threadHealthReporter = threadHealthReporter;
   }

   public void setObserver(Observer observer) {
      this.observer = observer;
   }

   public BuildInfo getBuildInfo() {
      return this.buildInfo;
   }

   public RuntimeInfo getRuntimeInfo() {
      return this.runtimeInfo;
   }

   public boolean isPreview() {
      return false;
   }

   public MetricRegistry getMetrics() {
      return this.metrics;
   }

   public StatsCollector getStatsCollector() {
      return this.statsCollector;
   }

   public void runLifecycleEvent(Record eventRecord, StageRuntime stageRuntime) throws StageException, PipelineRuntimeException {
      Batch batch = new BatchImpl(stageRuntime.getConfiguration().getInstanceName(), "", "", ImmutableList.of(eventRecord));
      ErrorSink errorSink = new ErrorSink();
      Preconditions.checkArgument(stageRuntime.getDefinition().getType().isOneOf(new StageType[]{StageType.EXECUTOR, StageType.TARGET}), "Invalid lifecycle event stage type: " + stageRuntime.getDefinition().getType());
      stageRuntime.execute(null, 1000, batch, null, errorSink, new EventSink(), new ProcessedSink(), new SourceResponseSinkImpl());
      if (!errorSink.getErrorRecords().isEmpty()) {
         String errorMessages = (String)errorSink.getErrorRecords().values().stream().flatMap(Collection::stream).map((record) -> {
            return record.getHeader().getErrorMessage();
         }).collect(Collectors.joining(", "));
         throw new PipelineRuntimeException(ContainerError.CONTAINER_0792, new Object[]{errorMessages});
      }
   }

   public void run(SourcePipe originPipe, List pipes, BadRecordsHandler badRecordsHandler, StatsAggregationHandler statsAggregationHandler) throws StageException, PipelineRuntimeException {
      this.originPipe = originPipe;
      this.pipes = pipes;
      this.badRecordsHandler = badRecordsHandler;
      this.statsAggregationHandler = statsAggregationHandler;
      this.runnerPool = new RunnerPool(pipes, this.pipeContext.getRuntimeStats(), this.runnersHistogram);
      this.running = true;

      try {
         LOG.debug("Staring pipeline with offset: {}", this.offsetTracker.getOffsets());
         if (originPipe.getStage().getStage() instanceof PushSource) {
            this.runPushSource();
         } else {
            this.runPollSource();
         }
      } catch (Throwable var6) {
         LOG.error("Pipeline execution failed", var6);
         this.sendPipelineErrorNotificationRequest(var6);
         this.errorNotification(originPipe, pipes, var6);
         Throwables.propagateIfInstanceOf(var6, StageException.class);
         Throwables.propagateIfInstanceOf(var6, PipelineRuntimeException.class);
         Throwables.propagate(var6);
      }

      if (this.resetOffset) {
         this.offsetTracker.resetOffset();
      }

   }

   private void runPushSource() throws StageException, PipelineRuntimeException {
      this.originPipe.getStage().setPushSourceContextDelegate(this);
      int batchSize = this.configuration.get("production.maxBatchSize", 50000);
      if (this.batchesToCapture > 0) {
         batchSize = this.snapshotBatchSize;
      }

      try {
         this.originPipe.process(this.offsetTracker.getOffsets(), batchSize, this);
      } catch (Throwable var3) {
         LOG.error("Origin Pipe failed", var3);
         if (this.exceptionFromExecution == null) {
            this.exceptionFromExecution = var3;
         }
      }

      if (this.exceptionFromExecution != null) {
         if (this.statsCollector != null) {
            if (this.exceptionFromExecution instanceof StageException) {
               this.statsCollector.errorCode(((StageException)this.exceptionFromExecution).getErrorCode());
            }

            if (this.exceptionFromExecution instanceof PipelineRuntimeException) {
               this.statsCollector.errorCode(((PipelineRuntimeException)this.exceptionFromExecution).getErrorCode());
            }
         }

         Throwables.propagateIfInstanceOf(this.exceptionFromExecution, StageException.class);
         Throwables.propagateIfInstanceOf(this.exceptionFromExecution, PipelineRuntimeException.class);
         Throwables.propagate(this.exceptionFromExecution);
      }

   }

   private FullPipeBatch createFullPipeBatch(String entityName, String previousOffset) {
      FullPipeBatch pipeBatch;
      if (this.batchesToCapture > 0) {
         pipeBatch = new FullPipeBatch(entityName, previousOffset, this.snapshotBatchSize, true);
      } else {
         pipeBatch = new FullPipeBatch(entityName, previousOffset, this.configuration.get("production.maxBatchSize", 50000), false);
      }

      pipeBatch.setRateLimiter(this.rateLimiter);
      return pipeBatch;
   }

   public BatchContext startBatch(BatchTimeCorrector batchTimeCorrector) {
      if (this.observer != null) {
         this.observer.reconfigure();
      }

      FullPipeBatch pipeBatch = this.createFullPipeBatch(null, null);
      BatchContextImpl batchContext = new BatchContextImpl(pipeBatch, this.originPipe.getStage().getDefinition().getRecordsByRef(), batchTimeCorrector);
      this.originPipe.prepareBatchContext(batchContext);
      PipelineEL.setConstantsInContext(this.pipelineConfiguration, this.originPipe.getStage().getContext().getUserContext(), this.pipelineStartTime);
      JobEL.setConstantsInContext(this.parameters);
      Iterator var4 = this.batchListenerList.iterator();

      while(var4.hasNext()) {
         BatchListener batchListener = (BatchListener)var4.next();
         batchListener.preBatch();
      }

      return batchContext;
   }

   public boolean processBatch(BatchContext batchCtx, String entity, String offset) {
      BatchContextImpl batchContext = (BatchContextImpl)batchCtx;
      Map memoryConsumedByStage = new HashMap();
      Map stageBatchMetrics = new HashMap();

      boolean var8;
      try {
         batchContext.ensureState();
         Map batchMetrics = this.originPipe.finishBatchContext(batchContext);
         if (this.isStatsAggregationEnabled()) {
            stageBatchMetrics.put(this.originPipe.getStage().getInfo().getInstanceName(), batchMetrics);
         }

         this.runSourceLessBatch(batchContext.getStartTime(), batchContext.getPipeBatch(), entity, offset, memoryConsumedByStage, stageBatchMetrics, batchContext.getBatchTimeCorrector());
         Iterator var19 = this.batchListenerList.iterator();

         while(var19.hasNext()) {
            BatchListener batchListener = (BatchListener)var19.next();
            batchListener.postBatch();
         }

         return true;
      } catch (Throwable var16) {
         Throwable e = var16;
         LOG.error("Can't process batch", var16);
         this.createFailureBatch(batchContext.getPipeBatch());
         ((StageContext)this.originPipe.getStage().getContext()).setStop(true);
         synchronized(this) {
            if (this.exceptionFromExecution == null) {
               this.exceptionFromExecution = e;
            }
         }

         var8 = false;
      } finally {
         batchContext.setProcessed(true);
         PipelineEL.unsetConstantsInContext();
         JobEL.unsetConstantsInContext();
      }

      return var8;
   }

   public void commitOffset(String entity, String offset) {
      this.offsetTracker.commitOffset(entity, offset);
   }

   public void reportError(String stage, ErrorMessage errorMessage) {
      this.batchErrorsHistogram.update(1);
      this.batchErrorMessagesMeter.mark(1L);
      this.batchErrorMessagesCounter.inc(1L);
      this.retainErrorMessagesInMemory(ImmutableMap.of(stage, ImmutableList.of(errorMessage)));
   }

   public void setFinished(boolean resetOffset) {
      this.finished = true;
      this.resetOffset = resetOffset;
      ((StageContext)this.originPipe.getStage().getContext()).setStop(true);
   }

   public void runPollSource() throws StageException, PipelineException {
      label58:
      while(true) {
         if (!this.offsetTracker.isFinished() && !this.stop && !this.finished) {
            if (this.threadHealthReporter != null) {
               this.threadHealthReporter.reportHealth("ProductionPipelineRunnable", -1, System.currentTimeMillis());
            }

            Iterator var1 = this.batchListenerList.iterator();

            while(var1.hasNext()) {
               BatchListener batchListener = (BatchListener)var1.next();
               batchListener.preBatch();
            }

            if (this.observer != null) {
               this.observer.reconfigure();
            }

            long start = System.currentTimeMillis();
            FullPipeBatch pipeBatch = this.createFullPipeBatch("$com.streamsets.datacollector.pollsource.offset$", (String)this.offsetTracker.getOffsets().get("$com.streamsets.datacollector.pollsource.offset$"));
            BatchTimeCorrector batchTimeCorrector = new BatchTimeCorrector();
            Map memoryConsumedByStage = new HashMap();
            Map stageBatchMetrics = new HashMap();
            this.processPipe(this.originPipe, pipeBatch, false, null, null, memoryConsumedByStage, stageBatchMetrics, batchTimeCorrector);
            String newOffset = pipeBatch.getNewOffset();

            try {
               this.runSourceLessBatch(start, pipeBatch, "$com.streamsets.datacollector.pollsource.offset$", newOffset, memoryConsumedByStage, stageBatchMetrics, batchTimeCorrector);
            } catch (Throwable var10) {
               this.createFailureBatch(pipeBatch);
               if (this.statsCollector != null) {
                  if (this.exceptionFromExecution instanceof StageException) {
                     this.statsCollector.errorCode(((StageException)this.exceptionFromExecution).getErrorCode());
                  }

                  if (this.exceptionFromExecution instanceof PipelineRuntimeException) {
                     this.statsCollector.errorCode(((PipelineRuntimeException)this.exceptionFromExecution).getErrorCode());
                  }
               }

               Throwables.propagateIfInstanceOf(var10, StageException.class);
               Throwables.propagateIfInstanceOf(var10, PipelineRuntimeException.class);
               Throwables.propagate(var10);
            }

            Iterator var8 = this.batchListenerList.iterator();

            while(true) {
               if (!var8.hasNext()) {
                  continue label58;
               }

               BatchListener batchListener = (BatchListener)var8.next();
               batchListener.postBatch();
            }
         }

         return;
      }
   }

   public void errorNotification(SourcePipe originPipe, List pipes, Throwable throwable) {
      Set listeners = Sets.newIdentityHashSet();
      Iterator var5 = this.batchListenerList.iterator();

      while(var5.hasNext()) {
         BatchListener batchListener = (BatchListener)var5.next();
         batchListener.postBatch();
      }

      listeners.addAll(new ArrayList(this.errorListeners));
      if (originPipe.getStage().getStage() instanceof ErrorListener) {
         listeners.add((ErrorListener)originPipe.getStage().getStage());
      }

      var5 = pipes.iterator();

      while(var5.hasNext()) {
         PipeRunner pipeRunner = (PipeRunner)var5.next();
         pipeRunner.forEach("", (pipe) -> {
            Stage stage = pipe.getStage().getStage();
            if (stage instanceof ErrorListener) {
               listeners.add((ErrorListener)stage);
            }

         });
      }

      var5 = listeners.iterator();

      while(var5.hasNext()) {
         ErrorListener listener = (ErrorListener)var5.next();

         try {
            listener.errorNotification(throwable);
         } catch (Exception var9) {
            String msg = Utils.format("Error in calling ErrorListenerStage {}: {}", new Object[]{listener.getClass().getName(), var9});
            LOG.error(msg, var9);
         }
      }

   }

   public void run(SourcePipe originPipe, List pipes, BadRecordsHandler badRecordsHandler, List stageOutputsToOverride, StatsAggregationHandler statsAggregationHandler) throws StageException, PipelineRuntimeException {
      throw new UnsupportedOperationException();
   }

   public void destroy(SourcePipe originPipe, List pipeRunners, BadRecordsHandler badRecordsHandler, StatsAggregationHandler statsAggregationHandler) throws StageException, PipelineRuntimeException {
      this.running = false;

      try {
         this.destroyLock.lock();
         if (this.runnerPool != null) {
            try {
               this.runnerPool.destroy();
            } catch (PipelineRuntimeException var23) {
               LOG.warn(var23.getMessage());
            }
         }

         int batchSize = this.configuration.get("production.maxBatchSize", 50000);
         long lastBatchTime = this.offsetTracker.getLastBatchTime();
         long start = System.currentTimeMillis();
         FullPipeBatch pipeBatch = new FullPipeBatch(null, null, batchSize, false);

         try {
            LOG.trace("Destroying origin pipe");
            pipeBatch.skipStage(originPipe);
            originPipe.destroy(pipeBatch);
         } catch (RuntimeException var22) {
            LOG.warn("Exception throw while destroying pipe", var22);
         }

         Iterator var11 = Lists.reverse(pipeRunners).iterator();

         while(true) {
            if (!var11.hasNext()) {
               if (!this.isStatsAggregationEnabled()) {
                  break;
               }

               List stats = new ArrayList();
               this.statsAggregatorRequests.drainTo(stats);
               Object timeSeriesString = this.pipelineConfigBean.constants.get("TIME_SERIES_ANALYSIS");
               boolean timeSeriesAnalysis = timeSeriesString != null ? (Boolean)timeSeriesString : true;

               String metricRegistryStr;
               try {
                  metricRegistryStr = ObjectMapperFactory.get().writer().writeValueAsString(this.metrics);
               } catch (Exception var21) {
                  throw new RuntimeException(Utils.format("Error converting metric json to string: {}", new Object[]{var21}), var21);
               }

               LOG.info("Queueing last batch of record to be sent to stats aggregator");
               stats.add(AggregatorUtil.createMetricJsonRecord(this.runtimeInfo.getId(), this.runtimeInfo.getMasterSDCId(), this.pipelineConfiguration.getMetadata(), false, timeSeriesAnalysis, true, metricRegistryStr));
               statsAggregationHandler.handle(null, null, stats);
               break;
            }

            PipeRunner pipeRunner = (PipeRunner)var11.next();
            FullPipeBatch finalPipeBatch = pipeBatch;
            pipeRunner.executeBatch(null, null, start, (pipe) -> {
               ((StageContext)pipe.getStage().getContext()).setLastBatchTime(lastBatchTime);
               String instanceName = pipe.getStage().getConfiguration().getInstanceName();

               try {
                  if (pipe instanceof StagePipe) {
                     if (pipe.getStage().getConfiguration().isInEventPath()) {
                        LOG.trace("Stage pipe {} is in event path, running last process", instanceName);
                        pipe.process(finalPipeBatch);
                     } else {
                        LOG.trace("Stage pipe {} is in data path, skipping it's processing.", instanceName);
                        finalPipeBatch.skipStage(pipe);
                     }
                  } else {
                     LOG.trace("Non stage pipe {}, running last process", instanceName);
                     pipe.process(finalPipeBatch);
                  }
               } finally {
                  try {
                     LOG.trace("Running destroy for {}", instanceName);
                     pipe.destroy(finalPipeBatch);
                  } catch (RuntimeException ex) {
                     LOG.warn("Exception throw while destroying pipe", ex);
                  }

               }

            });
            badRecordsHandler.handle(null, null, pipeBatch.getErrorSink(), pipeBatch.getSourceResponseSink());
            pipeBatch = new FullPipeBatch(null, null, batchSize, false);
            pipeBatch.skipStage(originPipe);
         }
      } finally {
         this.destroyLock.unlock();
      }

   }

   public List getBatchesOutput() {
      throw new UnsupportedOperationException();
   }

   public Map getCommittedOffsets() {
      return this.offsetTracker.getOffsets();
   }

   public void stop() throws PipelineException {
      this.stop = true;
      if (this.batchesToCapture > 0) {
         this.cancelSnapshot(this.snapshotName);
         this.snapshotStore.deleteSnapshot(this.pipelineName, this.revision, this.snapshotName);
      }

   }

   public boolean wasStopped() {
      return this.stop;
   }

   public void capture(String snapshotName, int batchSize, int batches) {
      Preconditions.checkArgument(batchSize > 0);
      this.snapshotName = snapshotName;
      this.snapshotBatchSize = batchSize;
      this.batchesToCapture = batches;
   }

   public void cancelSnapshot(String snapshotName) throws PipelineException {
      Preconditions.checkArgument(this.snapshotName != null && this.snapshotName.equals(snapshotName));
      synchronized(this) {
         this.snapshotBatchSize = 0;
         this.batchesToCapture = 0;
         this.capturedBatches.clear();
      }
   }

   private boolean processPipe(Pipe pipe, FullPipeBatch pipeBatch, boolean committed, String entityName, String newOffset, Map memoryConsumedByStage, Map stageBatchMetrics, BatchTimeCorrector batchTimeCorrector) throws PipelineRuntimeException, StageException {
      ((StageContext)pipe.getStage().getContext()).setLastBatchTime(this.offsetTracker.getLastBatchTime());
      ((StageContext)pipe.getStage().getContext()).setBatchTimeCorrector(batchTimeCorrector);
      if (!pipeBatch.isIdleBatch() && this.deliveryGuarantee == DeliveryGuarantee.AT_MOST_ONCE && pipe.getStage().getDefinition().getType() == StageType.TARGET && !committed) {
         this.offsetTracker.commitOffset(entityName, newOffset);
         committed = true;
      }

      pipe.process(pipeBatch);
      if (pipe instanceof StagePipe && this.isStatsAggregationEnabled()) {
         stageBatchMetrics.put(pipe.getStage().getInfo().getInstanceName(), ((StagePipe)pipe).getBatchMetrics());
      }

      return committed;
   }

   private void runSourceLessBatch(long start, FullPipeBatch pipeBatch, String entityName, String newOffset, Map memoryConsumedByStage, Map stageBatchMetrics, BatchTimeCorrector batchTimeCorrector) throws PipelineException, StageException {
      PipeRunner pipeRunner = null;

      try {
         pipeRunner = (PipeRunner)this.runnerPool.getRunner();
         this.executeRunner(pipeRunner, start, pipeBatch, entityName, newOffset, memoryConsumedByStage, stageBatchMetrics, batchTimeCorrector);
      } finally {
         if (pipeRunner != null) {
            this.runnerPool.returnRunner(pipeRunner);
         }

      }

   }

   private void executeRunner(PipeRunner pipeRunner, long start, FullPipeBatch pipeBatch, String entityName, String newOffset, Map memoryConsumedByStage, Map stageBatchMetrics, BatchTimeCorrector batchTimeCorrector) throws PipelineException, StageException {
      AtomicBoolean committed = new AtomicBoolean(false);
      String previousOffset = pipeBatch.getPreviousOffset();
      OffsetCommitTrigger offsetCommitTrigger = pipeRunner.getOffsetCommitTrigger();
      pipeRunner.executeBatch(entityName, newOffset, start, (pipe) -> {
         committed.set(this.processPipe(pipe, pipeBatch, committed.get(), entityName, newOffset, memoryConsumedByStage, stageBatchMetrics, batchTimeCorrector));
      });
      this.badRecordsHandler.handle(entityName, newOffset, pipeBatch.getErrorSink(), pipeBatch.getSourceResponseSink());
      if (!pipeBatch.isIdleBatch() && this.deliveryGuarantee == DeliveryGuarantee.AT_LEAST_ONCE && (offsetCommitTrigger == null || offsetCommitTrigger.commit())) {
         this.offsetTracker.commitOffset(entityName, newOffset);
      }

      long batchTime = System.currentTimeMillis() - start;
      long adjustmentTime = batchTimeCorrector.getBatchAdjustmentTime();
      long batchLocalIdleTime = batchTimeCorrector.getLocalIdleTime();
      long batchRemoteIdleTime = batchTimeCorrector.getRemoteIdleTime();
      LOG.debug("Batch time '{}'ms, adjustment '{}'ms, local idle time '{}'ms, remote idle time '{}'ms", new Object[]{batchTime, adjustmentTime, batchLocalIdleTime, batchRemoteIdleTime});
      batchTime += adjustmentTime;
      if (batchTime < 0L) {
         batchTime = -1L;
         batchLocalIdleTime = -1L;
         batchRemoteIdleTime = -1L;
         LOG.warn("Batch time after adjustment, '{}'ms, is negative. Setting batch and idle times to -1", batchTimeCorrector.getBatchAdjustmentTime());
      }

      this.batchProcessingTimer.update(batchTime, TimeUnit.MILLISECONDS);
      if (this.statsCollector != null) {
         this.statsCollector.getActiveStats().incrementBatchTimes(this.pipelineName, batchTime, batchLocalIdleTime, batchRemoteIdleTime);
         this.statsCollector.getActiveStats().incrementRecordCounts(this.pipelineName, (long)pipeBatch.getInputRecords(), (long)pipeBatch.getOutputRecords(), (long)pipeBatch.getErrorRecords());
      }

      this.batchCountCounter.inc();
      this.batchCountMeter.mark();
      this.batchInputRecordsHistogram.update(pipeBatch.getInputRecords());
      this.batchOutputRecordsHistogram.update(pipeBatch.getOutputRecords());
      this.batchErrorRecordsHistogram.update(pipeBatch.getErrorRecords());
      this.batchErrorsHistogram.update(pipeBatch.getErrorMessages());
      this.batchInputRecordsMeter.mark((long)pipeBatch.getInputRecords());
      this.batchOutputRecordsMeter.mark((long)pipeBatch.getOutputRecords());
      this.batchErrorRecordsMeter.mark((long)pipeBatch.getErrorRecords());
      this.batchErrorMessagesMeter.mark((long)pipeBatch.getErrorMessages());
      this.batchInputRecordsCounter.inc((long)pipeBatch.getInputRecords());
      this.batchOutputRecordsCounter.inc((long)pipeBatch.getOutputRecords());
      this.batchErrorRecordsCounter.inc((long)pipeBatch.getErrorRecords());
      this.batchErrorMessagesCounter.inc((long)pipeBatch.getErrorMessages());
      if (this.pipeContext != null) {
         this.pipeContext.getRuntimeStats().setLastBatchInputRecordsCount((long)pipeBatch.getInputRecords());
         this.pipeContext.getRuntimeStats().setLastBatchOutputRecordsCount((long)pipeBatch.getOutputRecords());
         this.pipeContext.getRuntimeStats().setLastBatchErrorRecordsCount((long)pipeBatch.getErrorRecords());
         this.pipeContext.getRuntimeStats().setLastBatchErrorMessagesCount((long)pipeBatch.getErrorMessages());
      }

      if (this.isStatsAggregationEnabled()) {
         Map pipelineBatchMetrics = new HashMap();
         pipelineBatchMetrics.put("pipelineBatchDuration", batchTime);
         pipelineBatchMetrics.put("batchCount", 1);
         pipelineBatchMetrics.put("batchInputRecords", pipeBatch.getInputRecords());
         pipelineBatchMetrics.put("batchOutputRecords", pipeBatch.getOutputRecords());
         pipelineBatchMetrics.put("batchErrorRecords", pipeBatch.getErrorRecords());
         pipelineBatchMetrics.put("batchErrors", pipeBatch.getErrorMessages());
         pipelineBatchMetrics.put("stageBatchMetrics", stageBatchMetrics);
         AggregatorUtil.enqueStatsRecord(AggregatorUtil.createMetricRecord(pipelineBatchMetrics), this.statsAggregatorRequests, this.configuration);
      }

      synchronized(this) {
         List snapshot = pipeBatch.getSnapshotsOfAllStagesOutput();
         if (this.batchesToCapture > 0 && ValidationUtil.isSnapshotOutputUsable(pipeBatch.getSnapshotsOfAllStagesOutput())) {
            if (!snapshot.isEmpty()) {
               this.capturedBatches.add(snapshot);
            }

            --this.batchesToCapture;
            if (this.batchesToCapture == 0) {
               this.snapshotBatchSize = 0;
               this.batchesToCapture = 0;
               if (!this.capturedBatches.isEmpty()) {
                  this.snapshotStore.save(this.pipelineName, this.revision, this.snapshotName, this.batchCountMeter.getCount(), this.capturedBatches);
                  this.capturedBatches.clear();
               }
            }
         }
      }

      Map errorRecords = pipeBatch.getErrorSink().getErrorRecords();
      Map errorMessages = pipeBatch.getErrorSink().getStageErrors();
      this.retainErrorMessagesInMemory(errorMessages);
      this.retainErrorRecordsInMemory(errorRecords);
      if (this.isStatsAggregationEnabled()) {
         List stats = new ArrayList();
         this.statsAggregatorRequests.drainTo(stats);
         this.statsAggregationHandler.handle(entityName, previousOffset, stats);
      }

   }

   public int produceEmptyBatchesForIdleRunners(long idleTime) throws PipelineException, StageException {
      LOG.debug("Checking if any active runner is idle");
      int counter = 0;

      try {
         this.destroyLock.lock();

         while(this.running && counter < this.pipes.size()) {
            ++counter;
            PipeRunner runner = null;

            try {
               runner = (PipeRunner)this.runnerPool.getIdleRunner(idleTime);
               Object pipeBatch;
               if (runner == null) {
                  pipeBatch = counter;
                  return (int)pipeBatch;
               }

               LOG.debug("Generating empty batch for runner: {}", runner.getRunnerId());
               this.pipeContext.getRuntimeStats().incIdleBatchCount();
               pipeBatch = new FullPipeBatch(null, null, 0, false);
               ((FullPipeBatch)pipeBatch).setIdleBatch(true);
               ((FullPipeBatch)pipeBatch).skipStage(this.originPipe);
               this.executeRunner(runner, System.currentTimeMillis(), (FullPipeBatch)pipeBatch, null, null, new HashMap(), new HashMap(), new BatchTimeCorrector());
            } finally {
               if (runner != null) {
                  this.runnerPool.returnRunner(runner);
               }

            }
         }

         return (int)counter;
      } finally {
         this.destroyLock.unlock();
      }
   }

   private void sendPipelineErrorNotificationRequest(Throwable throwable) {
      boolean offered = false;

      try {
         this.observeRequests.put(new PipelineErrorNotificationRequest(throwable));
         offered = true;
      } catch (InterruptedException var4) {
         LOG.warn("Interrupted while sending pipeline error notification request.");
         Thread.currentThread().interrupt();
      }

      if (!offered) {
         LOG.error("Could not submit alert request for pipeline ending error: {}", throwable, throwable);
      }

   }

   public SourceOffsetTracker getOffSetTracker() {
      return this.offsetTracker;
   }

   private void retainErrorMessagesInMemory(Map errorMessages) {
      if (!errorMessages.isEmpty()) {
         synchronized(this.stageToErrorMessagesMap) {
            Iterator var3 = errorMessages.entrySet().iterator();

            while(var3.hasNext()) {
               Map.Entry e = (Map.Entry)var3.next();
               EvictingQueue errorMessageList = (EvictingQueue)this.stageToErrorMessagesMap.computeIfAbsent((String)e.getKey(), (k) -> {
                  return EvictingQueue.create(this.configuration.get("production.maxPipelineErrors", 100));
               });
               errorMessageList.addAll((Collection)errorMessages.get(e.getKey()));
            }

         }
      }
   }

   private void retainErrorRecordsInMemory(Map errorRecords) {
      if (!errorRecords.isEmpty()) {
         synchronized(this.stageToErrorRecordsMap) {
            Iterator var3 = errorRecords.entrySet().iterator();

            while(var3.hasNext()) {
               Map.Entry e = (Map.Entry)var3.next();
               EvictingQueue errorRecordList = (EvictingQueue)this.stageToErrorRecordsMap.computeIfAbsent((String)e.getKey(), (k) -> {
                  return EvictingQueue.create(this.configuration.get("production.maxErrorRecordsPerStage", 100));
               });
               errorRecordList.addAll((Collection)((List)errorRecords.get(e.getKey())).stream().filter(Objects::nonNull).collect(Collectors.toList()));
            }

         }
      }
   }

   public List getErrorRecords(String instanceName, int size) {
      synchronized(this.stageToErrorRecordsMap) {
         if (this.stageToErrorRecordsMap != null && !this.stageToErrorRecordsMap.isEmpty() && this.stageToErrorRecordsMap.get(instanceName) != null && !((EvictingQueue)this.stageToErrorRecordsMap.get(instanceName)).isEmpty()) {
            return (List)(((EvictingQueue)this.stageToErrorRecordsMap.get(instanceName)).size() > size ? (new CopyOnWriteArrayList((Collection)this.stageToErrorRecordsMap.get(instanceName))).subList(0, size) : new CopyOnWriteArrayList((Collection)this.stageToErrorRecordsMap.get(instanceName)));
         } else {
            return Collections.emptyList();
         }
      }
   }

   public List getErrorMessages(String instanceName, int size) {
      synchronized(this.stageToErrorMessagesMap) {
         if (this.stageToErrorMessagesMap != null && !this.stageToErrorMessagesMap.isEmpty() && this.stageToErrorMessagesMap.get(instanceName) != null && !((EvictingQueue)this.stageToErrorMessagesMap.get(instanceName)).isEmpty()) {
            return (List)(((EvictingQueue)this.stageToErrorMessagesMap.get(instanceName)).size() > size ? (new CopyOnWriteArrayList((Collection)this.stageToErrorMessagesMap.get(instanceName))).subList(0, size) : new CopyOnWriteArrayList((Collection)this.stageToErrorMessagesMap.get(instanceName)));
         } else {
            return Collections.emptyList();
         }
      }
   }

   private void createFailureBatch(FullPipeBatch pipeBatch) {
      if (this.pipelineConfigBean.shouldCreateFailureSnapshot) {
         try {
            Iterator var2 = this.snapshotStore.getSummaryForPipeline(this.pipelineName, this.revision).iterator();

            while(var2.hasNext()) {
               SnapshotInfo info = (SnapshotInfo)var2.next();
               if (info.isFailureSnapshot()) {
                  LOG.trace("Skipping creation of failure snapshot as {} already exists.", info.getId());
                  return;
               }
            }

            String snapshotName = "Failure_" + UUID.randomUUID().toString();
            String snapshotLabel = "Failure at " + LocalDateTime.now().toString();
            this.snapshotStore.create("", this.pipelineName, this.revision, snapshotName, snapshotLabel, true);
            this.snapshotStore.save(this.pipelineName, this.revision, snapshotName, -1L, ImmutableList.of(pipeBatch.createFailureSnapshot()));
         } catch (PipelineException var4) {
            LOG.error("Can't serialize failure snapshot", var4);
         }

      }
   }

   public void registerListener(BatchListener batchListener) {
      this.batchListenerList.add(batchListener);
   }

   private boolean isStatsAggregationEnabled() {
      return null != this.statsAggregatorRequests;
   }

   public void setRuntimeConfiguration(PipeContext pipeContext, PipelineConfiguration pipelineConfiguration, PipelineConfigBean pipelineConfigBean) {
      this.pipeContext = pipeContext;
      this.pipelineConfiguration = pipelineConfiguration;
      this.pipelineConfigBean = pipelineConfigBean;
   }
}
