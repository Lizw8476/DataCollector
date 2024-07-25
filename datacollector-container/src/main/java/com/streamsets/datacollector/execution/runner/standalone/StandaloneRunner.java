package com.streamsets.datacollector.execution.runner.standalone;

import com.codahale.metrics.Gauge;
import com.codahale.metrics.MetricRegistry;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.streamsets.datacollector.alerts.AlertsUtil;
import com.streamsets.datacollector.callback.CallbackInfo;
import com.streamsets.datacollector.callback.CallbackObjectType;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.RuleDefinition;
import com.streamsets.datacollector.config.RuleDefinitions;
import com.streamsets.datacollector.config.StageConfiguration;
import com.streamsets.datacollector.creation.PipelineBeanCreator;
import com.streamsets.datacollector.creation.PipelineConfigBean;
import com.streamsets.datacollector.el.JobEL;
import com.streamsets.datacollector.el.PipelineEL;
import com.streamsets.datacollector.event.json.MetricRegistryJson;
import com.streamsets.datacollector.execution.AbstractRunner;
import com.streamsets.datacollector.execution.PipelineState;
import com.streamsets.datacollector.execution.PipelineStatus;
import com.streamsets.datacollector.execution.Runner;
import com.streamsets.datacollector.execution.Snapshot;
import com.streamsets.datacollector.execution.SnapshotInfo;
import com.streamsets.datacollector.execution.SnapshotStore;
import com.streamsets.datacollector.execution.StateListener;
import com.streamsets.datacollector.execution.alerts.AlertInfo;
import com.streamsets.datacollector.execution.metrics.MetricsEventRunnable;
import com.streamsets.datacollector.execution.runner.RetryUtils;
import com.streamsets.datacollector.execution.runner.common.DataObserverRunnable;
import com.streamsets.datacollector.execution.runner.common.MetricObserverRunnable;
import com.streamsets.datacollector.execution.runner.common.PipelineRunnerException;
import com.streamsets.datacollector.execution.runner.common.ProduceEmptyBatchesForIdleRunnersRunnable;
import com.streamsets.datacollector.execution.runner.common.ProductionObserver;
import com.streamsets.datacollector.execution.runner.common.ProductionPipeline;
import com.streamsets.datacollector.execution.runner.common.ProductionPipelineBuilder;
import com.streamsets.datacollector.execution.runner.common.ProductionPipelineRunnable;
import com.streamsets.datacollector.execution.runner.common.ProductionPipelineRunner;
import com.streamsets.datacollector.execution.runner.common.RulesConfigLoader;
import com.streamsets.datacollector.execution.runner.common.ThreadHealthReporter;
import com.streamsets.datacollector.execution.runner.common.dagger.PipelineProviderModule;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.masking.PIIMasker;
import com.streamsets.datacollector.metrics.MetricsConfigurator;
import com.streamsets.datacollector.runner.Observer;
import com.streamsets.datacollector.runner.Pipeline;
import com.streamsets.datacollector.runner.PipelineRunner;
import com.streamsets.datacollector.runner.PipelineRuntimeException;
import com.streamsets.datacollector.runner.UserContext;
import com.streamsets.datacollector.runner.production.OffsetFileUtil;
import com.streamsets.datacollector.runner.production.ProductionSourceOffsetTracker;
import com.streamsets.datacollector.runner.production.RulesConfigLoaderRunnable;
import com.streamsets.datacollector.runner.production.SourceOffset;
import com.streamsets.datacollector.store.PipelineInfo;
import com.streamsets.datacollector.store.PipelineStoreException;
import com.streamsets.datacollector.usagestats.StatsCollector;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.datacollector.util.LogUtil;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.dc.execution.manager.standalone.ResourceManager;
import com.streamsets.dc.execution.manager.standalone.ThreadUsage;
import com.streamsets.pipeline.api.ErrorListener;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import dagger.ObjectGraph;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import javax.inject.Inject;
import javax.inject.Named;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

public class StandaloneRunner extends AbstractRunner implements StateListener {
   private static final Logger LOG = LoggerFactory.getLogger(StandaloneRunner.class);
   public static final String STATS_NULL_TARGET = "com_streamsets_pipeline_stage_destination_devnull_StatsNullDTarget";
   public static final String STATS_DPM_DIRECTLY_TARGET = "com_streamsets_pipeline_stage_destination_devnull_StatsDpmDirectlyDTarget";
   public static final String CAPTURE_SNAPSHOT_ON_START = "capture.snapshot.on.start";
   public static final boolean CAPTURE_SNAPSHOT_ON_START_DEFAULT = false;
   public static final String SNAPSHOT_NUM_BATCHES = "snapshot.num.batches";
   public static final int SNAPSHOT_NUM_BATCHES_DEFAULT = 1;
   public static final String SNAPSHOT_BATCH_SIZE = "snapshot.batch.size";
   public static final int SNAPSHOT_BATCH_SIZE_DEFAULT = 10;
   public static final String RUNNER_RESTART_PIPELINES = "runner.boot.pipeline.restart";
   public static final boolean RUNNER_RESTART_PIPELINES_DEFAULT = true;
   private static final ImmutableList RESET_OFFSET_DISALLOWED_STATUSES;
   private static final ImmutableSet FORCE_QUIT_ALLOWED_STATES;
   @Inject
   SnapshotStore snapshotStore;
   @Inject
   @Named("runnerExecutor")
   SafeScheduledExecutorService runnerExecutor;
   @Inject
   ResourceManager resourceManager;
   private final StatsCollector statsCollector;
   private final ObjectGraph objectGraph;
   private String pipelineTitle = null;
   private String token;
   private ThreadHealthReporter threadHealthReporter;
   private DataObserverRunnable observerRunnable;
   private ProductionPipeline prodPipeline;
   private MetricsEventRunnable metricsEventRunnable;
   private int maxRetries;
   private ScheduledFuture retryFuture;
   private ProductionPipelineRunnable pipelineRunnable;
   private boolean isRetrying;
   private volatile boolean isClosed;
   private volatile String metricsForRetry;
   private final List errorListeners;
   private static final Map VALID_TRANSITIONS;

   public StandaloneRunner(String name, String rev, StatsCollector statsCollector, ObjectGraph objectGraph) {
      super(name, rev);
      this.statsCollector = statsCollector;
      this.objectGraph = objectGraph;
      this.errorListeners = new ArrayList();
      objectGraph.inject(this);
      PipelineBeanCreator.prepareForConnections(this.getConfiguration(), this.getRuntimeInfo());
   }

   public void addErrorListener(ErrorListener errorListener) {
      this.errorListeners.add(errorListener);
   }

   public void prepareForDataCollectorStart(String user, List groups) throws PipelineException {
      PipelineStatus status = this.getState().getStatus();

      try {
         MDC.put("s-user", PIIMasker.maskIfNeededByHash(user));
         LogUtil.injectPipelineInMDC(this.getPipelineTitle(), this.getName());
         LOG.info("Pipeline {} with rev {} is in state: {}", new Object[]{this.getName(), this.getRev(), status});
         String msg = null;
         List transitions = new ArrayList();
         switch (status) {
            case STARTING:
               msg = "Pipeline was in STARTING state, setting it to DISCONNECTING";
               transitions.add(PipelineStatus.DISCONNECTING);
               transitions.add(PipelineStatus.DISCONNECTED);
               break;
            case RETRY:
               msg = "Pipeline was in RETRY state, setting it to DISCONNECTING";
               transitions.add(PipelineStatus.DISCONNECTING);
               transitions.add(PipelineStatus.DISCONNECTED);
               break;
            case CONNECTING:
               msg = "Pipeline was in CONNECTING state, setting it to DISCONNECTING";
               transitions.add(PipelineStatus.DISCONNECTING);
               transitions.add(PipelineStatus.DISCONNECTED);
               break;
            case RUNNING:
               msg = "Pipeline was in RUNNING state, setting it to DISCONNECTING";
               transitions.add(PipelineStatus.DISCONNECTING);
               transitions.add(PipelineStatus.DISCONNECTED);
               break;
            case DISCONNECTING:
               msg = "Pipeline was in DISCONNECTING state, setting it to DISCONNECTED";
               transitions.add(PipelineStatus.DISCONNECTED);
               break;
            case STARTING_ERROR:
               msg = "Pipeline was in STARTING_ERROR state, setting it to START_ERROR";
               transitions.add(PipelineStatus.START_ERROR);
               break;
            case STOPPING_ERROR:
               msg = "Pipeline was in STOPPING_ERROR state, setting it to STOP_ERROR";
               transitions.add(PipelineStatus.STOP_ERROR);
               break;
            case RUNNING_ERROR:
               msg = "Pipeline was in RUNNING_ERROR state, setting it to terminal state of RUN_ERROR";
               transitions.add(PipelineStatus.RUN_ERROR);
               break;
            case STOPPING:
               msg = "Pipeline was in STOPPING state, setting it to terminal state of STOPPED";
               transitions.add(PipelineStatus.STOPPED);
               break;
            case FINISHING:
               msg = "Pipeline was in FINISHING state, setting it to terminal state of FINISHED";
               transitions.add(PipelineStatus.FINISHED);
            case DISCONNECTED:
            case RUN_ERROR:
            case EDITED:
            case FINISHED:
            case KILLED:
            case START_ERROR:
            case STOPPED:
            case STOP_ERROR:
               break;
            default:
               throw new IllegalStateException(Utils.format("Pipeline in undefined state: '{}'", new Object[]{status}));
         }

         if (msg != null) {
            LOG.debug(msg);
         }

         Iterator var6 = transitions.iterator();

         while(var6.hasNext()) {
            PipelineStatus t = (PipelineStatus)var6.next();
            this.setStateTransition(user, t, msg, null);
         }
      } finally {
         MDC.clear();
      }

   }

   public void onDataCollectorStart(String user, List groups) throws PipelineException {
      try {
         MDC.put("s-user", PIIMasker.maskIfNeededByHash(user));
         LogUtil.injectPipelineInMDC(this.getPipelineTitle(), this.getName());
         PipelineState pipelineState = this.getState();
         PipelineStatus status = pipelineState.getStatus();
         LOG.info("Pipeline '{}::{}' has status: '{}'", new Object[]{this.getName(), this.getRev(), status});
         Iterator var5 = this.getSnapshotsInfo().iterator();

         while(var5.hasNext()) {
            SnapshotInfo snapshotInfo = (SnapshotInfo)var5.next();
            if (snapshotInfo.isInProgress()) {
               this.snapshotStore.deleteSnapshot(snapshotInfo.getName(), snapshotInfo.getRev(), snapshotInfo.getId());
            }
         }

         if (status == PipelineStatus.DISCONNECTED) {
            Configuration configuration = (Configuration)this.objectGraph.get(Configuration.class);
            boolean restartPipelines = configuration.get("runner.boot.pipeline.restart", true);
            if (!restartPipelines) {
               this.setStateTransition(user, PipelineStatus.STOPPED, "Pipeline was in DISCONNECTED state, changing it to STOPPED", null);
            } else {
               String msg = "Pipeline was in DISCONNECTED state, changing it to CONNECTING";
               LOG.debug(msg);
               this.loadStartPipelineContextFromState(user, groups);
               this.retryOrStart(this.getStartPipelineContext(), configuration);
            }
         } else {
            LOG.error("Pipeline cannot start with status: '{}'", status);
         }
      } finally {
         MDC.clear();
      }

   }

   private void retryOrStart(Runner.StartPipelineContext context, Configuration configuration) throws PipelineException {
      PipelineState pipelineState = this.getState();
      if (pipelineState.getRetryAttempt() != 0 && pipelineState.getStatus() != PipelineStatus.DISCONNECTED) {
         this.setStateTransition(context.getUser(), PipelineStatus.RETRY, "Changing the state to RETRY on startup", null);
         this.isRetrying = true;
         this.metricsForRetry = this.getState().getMetrics();
      } else {
         this.prepareForStartInternal(context);
         if (configuration.get("capture.snapshot.on.start", false)) {
            int numBatches = configuration.get("snapshot.num.batches", 1);
            int batchSize = configuration.get("snapshot.batch.size", 10);
            LOG.info("Capturing {} batches of snapshot with size {}", numBatches, batchSize);
            this.startAndCaptureSnapshot(context, "default", "default", numBatches, batchSize);
         } else {
            this.startInternal(context);
         }
      }

   }

   public void onDataCollectorStop(String user) throws PipelineException {
      try {
         MDC.put("s-user", PIIMasker.maskIfNeededByHash(user));
         LogUtil.injectPipelineInMDC(this.getPipelineTitle(), this.getName());
         if (this.getState().getStatus() != PipelineStatus.RETRY) {
            if (this.getState().getStatus().isActive() && this.getState().getStatus() != PipelineStatus.DISCONNECTED) {
               LOG.info("Stopping pipeline {}::{}", this.getName(), this.getRev());

               try {
                  try {
                     this.setStateTransition(user, PipelineStatus.DISCONNECTING, "Stopping the pipeline as SDC is shutting down", null);
                  } catch (PipelineRunnerException var7) {
                     LOG.warn("Cannot transition to PipelineStatus.DISCONNECTING: {}", var7.toString(), var7);
                  }

                  this.stopPipeline(true);
               } catch (Exception var8) {
                  LOG.warn("Error while stopping the pipeline: {} ", var8.toString(), var8);
               }

               return;
            }

            LOG.info("Pipeline '{}'::'{}' is no longer active", this.getName(), this.getRev());
            return;
         }

         LOG.info("Pipeline '{}'::'{}' is in retry", this.getName(), this.getRev());
         this.retryFuture.cancel(true);
         this.setStateTransition(user, PipelineStatus.DISCONNECTING, null, null);
         this.setStateTransition(user, PipelineStatus.DISCONNECTED, "Disconnected as SDC is shutting down", null);
      } finally {
         MDC.clear();
      }

   }

   public String getPipelineTitle() throws PipelineException {
      if (this.pipelineTitle == null) {
         PipelineInfo pipelineInfo = this.getPipelineStore().getInfo(this.getName());
         this.pipelineTitle = pipelineInfo.getTitle();
      }

      return this.pipelineTitle;
   }

   public synchronized void resetOffset(String user) throws PipelineStoreException, PipelineRunnerException {
      PipelineStatus status = this.getState().getStatus();
      LOG.debug("Resetting offset for pipeline {}, {}", this.getName(), this.getRev());
      if (RESET_OFFSET_DISALLOWED_STATUSES.contains(status)) {
         throw new PipelineRunnerException(ContainerError.CONTAINER_0104, new Object[]{this.getName()});
      } else {
         ProductionSourceOffsetTracker offsetTracker = new ProductionSourceOffsetTracker(this.getName(), this.getRev(), this.getRuntimeInfo());
         offsetTracker.resetOffset();
      }
   }

   public SourceOffset getCommittedOffsets() throws PipelineException {
      return OffsetFileUtil.getOffset(this.getRuntimeInfo(), this.getName(), this.getRev());
   }

   public void updateCommittedOffsets(SourceOffset sourceOffset) throws PipelineException {
      PipelineStatus status = this.getState().getStatus();
      if (status.isActive()) {
         throw new PipelineRunnerException(ContainerError.CONTAINER_0118, new Object[]{this.getName()});
      } else {
         OffsetFileUtil.saveSourceOffset(this.getRuntimeInfo(), this.getName(), this.getRev(), sourceOffset);
      }
   }

   public void stop(String user) throws PipelineException {
      this.checkStatusTransition(PipelineStatus.STOPPED);
      this.stopPipeline(false);
   }

   public void forceQuit(String user) throws PipelineException {
      if (this.pipelineRunnable != null && FORCE_QUIT_ALLOWED_STATES.contains(this.getState().getStatus())) {
         LOG.debug("Force Quit the pipeline '{}'::'{}'", this.getName(), this.getRev());
         this.pipelineRunnable.forceQuit();
      } else {
         LOG.info("Ignoring force quit request because pipeline is in {} state", this.getState().getStatus());
      }

   }

   public Object getMetrics() throws PipelineStoreException {
      if (this.prodPipeline != null) {
         Object metrics = this.prodPipeline.getPipeline().getRunner().getMetrics();
         return metrics == null && this.getState().getStatus().isActive() ? this.metricsForRetry : metrics;
      } else {
         return null;
      }
   }

   public String captureSnapshot(String user, String snapshotName, String snapshotLabel, int batches, int batchSize) throws PipelineException {
      if (batchSize <= 0) {
         throw new PipelineRunnerException(ContainerError.CONTAINER_0107, new Object[]{batchSize});
      } else {
         return this.captureSnapshot(user, snapshotName, snapshotLabel, batches, batchSize, true);
      }
   }

   public String captureSnapshot(String user, String snapshotName, String snapshotLabel, int batches, int batchSize, boolean checkState) throws PipelineException {
      int maxBatchSize = this.getConfiguration().get("snapshot.maxBatchSize", 50000);
      if (batchSize > maxBatchSize) {
         batchSize = maxBatchSize;
      }

      LOG.debug("Capturing snapshot with batch size {}", batchSize);
      if (checkState) {
         this.checkState(this.getState().getStatus().equals(PipelineStatus.RUNNING), ContainerError.CONTAINER_0105);
      }

      SnapshotInfo snapshotInfo = this.snapshotStore.create(user, this.getName(), this.getRev(), snapshotName, snapshotLabel, false);
      this.prodPipeline.captureSnapshot(snapshotName, batchSize, batches);
      return snapshotInfo.getId();
   }

   public String updateSnapshotLabel(String snapshotName, String snapshotLabel) throws PipelineException {
      SnapshotInfo snapshotInfo = this.snapshotStore.updateLabel(this.getName(), this.getRev(), snapshotName, snapshotLabel);
      return snapshotInfo != null ? snapshotInfo.getId() : null;
   }

   public Snapshot getSnapshot(String id) throws PipelineException {
      return this.snapshotStore.get(this.getName(), this.getRev(), id);
   }

   public List getSnapshotsInfo() throws PipelineException {
      return this.snapshotStore.getSummaryForPipeline(this.getName(), this.getRev());
   }

   public void deleteSnapshot(String id) throws PipelineException {
      Snapshot snapshot = this.getSnapshot(id);
      if (snapshot != null && snapshot.getInfo() != null && snapshot.getInfo().isInProgress()) {
         this.prodPipeline.cancelSnapshot(snapshot.getInfo().getId());
      }

      this.snapshotStore.deleteSnapshot(this.getName(), this.getRev(), id);
   }

   public List getErrorRecords(String stage, int max) {
      return this.prodPipeline != null ? this.prodPipeline.getErrorRecords(stage, max) : Collections.emptyList();
   }

   public List getErrorMessages(String stage, int max) {
      return this.prodPipeline != null ? this.prodPipeline.getErrorMessages(stage, max) : Collections.emptyList();
   }

   public List getSampledRecords(String sampleId, int max) throws PipelineRunnerException, PipelineStoreException {
      this.checkState(this.getState().getStatus().isActive(), ContainerError.CONTAINER_0106);
      return this.observerRunnable.getSampledRecords(sampleId, max);
   }

   public List getAlerts() throws PipelineException {
      List alertInfoList = new ArrayList();
      MetricRegistry metrics = (MetricRegistry)this.getMetrics();
      if (metrics != null) {
         RuleDefinitions ruleDefinitions = this.getPipelineStore().retrieveRules(this.getName(), this.getRev());
         Iterator var4 = ruleDefinitions.getMetricsRuleDefinitions().iterator();

         RuleDefinition ruleDefinition;
         Gauge gauge;
         while(var4.hasNext()) {
            ruleDefinition = (RuleDefinition)var4.next();
            gauge = MetricsConfigurator.getGauge(metrics, AlertsUtil.getAlertGaugeName(ruleDefinition.getId()));
            if (gauge != null) {
               alertInfoList.add(new AlertInfo(this.getName(), ruleDefinition, gauge));
            }
         }

         var4 = ruleDefinitions.getAllDataRuleDefinitions().iterator();

         while(var4.hasNext()) {
            ruleDefinition = (RuleDefinition)var4.next();
            gauge = MetricsConfigurator.getGauge(metrics, AlertsUtil.getAlertGaugeName(ruleDefinition.getId()));
            if (gauge != null) {
               alertInfoList.add(new AlertInfo(this.getName(), ruleDefinition, gauge));
            }
         }
      }

      return alertInfoList;
   }

   public boolean deleteAlert(String alertId) throws PipelineRunnerException, PipelineStoreException {
      this.checkState(this.getState().getStatus().isActive(), ContainerError.CONTAINER_0402);
      MetricsConfigurator.resetCounter((MetricRegistry)this.getMetrics(), AlertsUtil.getUserMetricName(alertId));
      return MetricsConfigurator.removeGauge((MetricRegistry)this.getMetrics(), AlertsUtil.getAlertGaugeName(alertId), this.getName(), this.getRev());
   }

   public void stateChanged(PipelineStatus pipelineStatus, String message, Map attributes) throws PipelineRuntimeException {
      try {
         Map allAttributes = null;
         if (attributes != null) {
            allAttributes = new HashMap();
            allAttributes.putAll(this.getState().getAttributes());
            allAttributes.putAll(attributes);
         }

         if ((pipelineStatus == PipelineStatus.FINISHED || pipelineStatus == PipelineStatus.STARTING_ERROR || pipelineStatus == PipelineStatus.RUNNING_ERROR) && this.metricsEventRunnable != null) {
            this.metricsEventRunnable.onStopOrFinishPipeline();
         }

         this.setStateTransition(this.getState().getUser(), pipelineStatus, message, allAttributes);
      } catch (PipelineRunnerException | PipelineStoreException var5) {
         throw new PipelineRuntimeException(var5.getErrorCode(), new Object[]{var5});
      }
   }

   private void setStateTransition(String user, PipelineStatus toStatus, String message, Map attributes) throws PipelineStoreException, PipelineRunnerException {
      PipelineState fromState;
      PipelineState pipelineState;
      synchronized(this) {
         fromState = this.getState();

         try {
            this.checkStatusTransition(toStatus);
         } catch (PipelineRunnerException var17) {
            if (!fromState.getStatus().isActive()) {
               throw var17;
            }

            if (!fromState.getStatus().equals(toStatus)) {
               LOG.warn("Invalid transition for pipeline {} from {} to {}, forcing transition anyway.", new Object[]{fromState.getPipelineId(), fromState.getStatus().name(), toStatus.name(), var17});
            }
         }

         long nextRetryTimeStamp = fromState.getNextRetryTimeStamp();
         int retryAttempt = fromState.getRetryAttempt();
         String metricString = null;
         if (!toStatus.isActive() || toStatus == PipelineStatus.DISCONNECTED || toStatus == PipelineStatus.RETRY && fromState.getStatus() != PipelineStatus.CONNECTING) {
            Object metrics = this.getMetrics();
            if (metrics != null) {
               ObjectMapper objectMapper = ObjectMapperFactory.get();

               try {
                  metricString = objectMapper.writeValueAsString(metrics);
               } catch (JsonProcessingException var16) {
                  throw new PipelineStoreException(ContainerError.CONTAINER_0210, new Object[]{var16.toString(), var16});
               }

               this.getEventListenerManager().broadcastMetrics(this.getName(), metricString);
            }

            if (metricString == null) {
               metricString = this.getState().getMetrics();
            }
         }

         if (toStatus == PipelineStatus.RETRY && fromState.getStatus() != PipelineStatus.CONNECTING) {
            retryAttempt = fromState.getRetryAttempt() + 1;
            if (retryAttempt > this.maxRetries && this.maxRetries != -1) {
               LOG.info("Retry attempt '{}' is greater than max no of retries '{}'", retryAttempt, this.maxRetries);
               toStatus = PipelineStatus.RUN_ERROR;
               retryAttempt = 0;
               nextRetryTimeStamp = 0L;
            } else {
               nextRetryTimeStamp = RetryUtils.getNextRetryTimeStamp(retryAttempt, System.currentTimeMillis());
               this.isRetrying = true;
               this.metricsForRetry = metricString;
            }
         } else if (!toStatus.isActive()) {
            retryAttempt = 0;
            nextRetryTimeStamp = 0L;
         }

         pipelineState = this.getPipelineStateStore().saveState(user, this.getName(), this.getRev(), toStatus, message, attributes, ExecutionMode.STANDALONE, metricString, retryAttempt, nextRetryTimeStamp);
         if (toStatus == PipelineStatus.RETRY) {
            this.retryFuture = this.scheduleForRetries(this.runnerExecutor);
         }
      }

      this.statsCollector.pipelineStatusChanged(toStatus, this.getPipelineConfigurationIfExists(user), this.getPipeline());
      this.getEventListenerManager().broadcastStateChange(fromState, pipelineState, ThreadUsage.STANDALONE, OffsetFileUtil.getOffsets(this.getRuntimeInfo(), this.getName(), this.getRev()));
   }

   private void checkState(boolean expr, ContainerError error, Object... args) throws PipelineRunnerException {
      if (!expr) {
         throw new PipelineRunnerException(error, args);
      }
   }

   private void checkStatusTransition(PipelineStatus toStatus) throws PipelineStoreException, PipelineRunnerException {
      PipelineState fromState = this.getState();
      this.checkState(((Set)VALID_TRANSITIONS.get(fromState.getStatus())).contains(toStatus), ContainerError.CONTAINER_0102, fromState.getStatus(), toStatus);
   }

   public void prepareForStart(Runner.StartPipelineContext context) throws PipelineStoreException, PipelineRunnerException {
      this.checkStatusTransition(PipelineStatus.STARTING);
      this.prepareForStartInternal(context);
   }

   private void prepareForStartInternal(Runner.StartPipelineContext context) throws PipelineStoreException, PipelineRunnerException {
      if (!this.resourceManager.requestRunnerResources(ThreadUsage.STANDALONE)) {
         throw new PipelineRunnerException(ContainerError.CONTAINER_0166, new Object[]{this.getName()});
      } else {
         LOG.info("Preparing to start pipeline '{}::{}'", this.getName(), this.getRev());
         this.setStartPipelineContext(context);
         this.setStateTransition(context.getUser(), PipelineStatus.STARTING, null, this.createNewStateAttributes());
         this.token = UUID.randomUUID().toString();
      }
   }

   public void prepareForStop(String user) throws PipelineStoreException, PipelineRunnerException {
      LOG.info("Preparing to stop pipeline");
      this.checkStatusTransition(PipelineStatus.STOPPING);
      if (this.getState().getStatus() == PipelineStatus.RETRY) {
         this.retryFuture.cancel(true);
         this.setStateTransition(user, PipelineStatus.STOPPING, null, null);
         this.setStateTransition(user, PipelineStatus.STOPPED, "Stopped while the pipeline was in RETRY state", null);
      } else {
         this.setStateTransition(user, PipelineStatus.STOPPING, null, null);
      }

   }

   public void start(Runner.StartPipelineContext context) throws PipelineException {
      this.checkStatusTransition(PipelineStatus.RUNNING);
      this.startInternal(context);
   }

   private void startInternal(Runner.StartPipelineContext context) throws PipelineException {
      this.startPipeline(context);
      LOG.debug("Starting the runnable for pipeline {} {}", this.getName(), this.getRev());
      if (!this.pipelineRunnable.isStopped()) {
         this.pipelineRunnable.run();
      }

   }

   private void startPipeline(Runner.StartPipelineContext context) throws PipelineException {
      Utils.checkState(!this.isClosed, Utils.formatL("Cannot start the pipeline '{}::{}' as the runner is already closed", new Object[]{this.getName(), this.getRev()}));
      synchronized(this) {
         try {
            LOG.info("Starting pipeline {} {}", this.getName(), this.getRev());
            this.setStartPipelineContext(context);
            UserContext runningUser = new UserContext(context.getUser(), this.getRuntimeInfo().isDPMEnabled(), this.getConfiguration().get("dpm.alias.name.enabled", false), context.getGroups(), context.getEmail());
            PipelineConfiguration pipelineConfiguration = this.getPipelineConf(this.getName(), this.getRev(), runningUser.getUser());
            List errors = new ArrayList();
            PipelineEL.setConstantsInContext(pipelineConfiguration, runningUser, this.getState().getTimeStamp());
            PipelineConfigBean pipelineConfigBean = PipelineBeanCreator.get().create(pipelineConfiguration, errors, this.getStartPipelineContext().getRuntimeParameters(), context.getUser(), this.getConnections());
            if (pipelineConfigBean == null) {
               throw new PipelineRuntimeException(ContainerError.CONTAINER_0116, new Object[]{errors});
            }

            JobEL.setConstantsInContext(pipelineConfigBean.constants);
            this.maxRetries = pipelineConfigBean.retryAttempts;
            BlockingQueue productionObserveRequests = new ArrayBlockingQueue(this.getConfiguration().get("observer.queue.size", 100), true);
            BlockingQueue statsQueue = null;
            boolean statsAggregationEnabled = this.isStatsAggregationEnabled(pipelineConfiguration);
            if (statsAggregationEnabled) {
               statsQueue = new ArrayBlockingQueue(this.getConfiguration().get("stats.queue.size", 1000), true);
            }

            ObjectGraph objectGraph = this.objectGraph.plus(new Object[]{new PipelineProviderModule(this.getName(), pipelineConfiguration.getTitle(), this.getRev(), statsAggregationEnabled, pipelineConfigBean.constants)});
            this.threadHealthReporter = (ThreadHealthReporter)objectGraph.get(ThreadHealthReporter.class);
            this.observerRunnable = (DataObserverRunnable)objectGraph.get(DataObserverRunnable.class);
            this.metricsEventRunnable = (MetricsEventRunnable)objectGraph.get(MetricsEventRunnable.class);
            ImmutableList.Builder taskBuilder = ImmutableList.builder();
            ProductionObserver productionObserver = (ProductionObserver)objectGraph.get(Observer.class);
            productionObserver.setPipelineStartTime(this.getState().getTimeStamp());
            RulesConfigLoader rulesConfigLoader = (RulesConfigLoader)objectGraph.get(RulesConfigLoader.class);
            RulesConfigLoaderRunnable rulesConfigLoaderRunnable = (RulesConfigLoaderRunnable)objectGraph.get(RulesConfigLoaderRunnable.class);
            MetricObserverRunnable metricObserverRunnable = (MetricObserverRunnable)objectGraph.get(MetricObserverRunnable.class);
            ProductionPipelineRunner runner = (ProductionPipelineRunner)objectGraph.get(PipelineRunner.class);
            runner.addErrorListeners(this.errorListeners);
            MetricRegistryJson metricRegistryJson;
            if (this.isRetrying) {
               ObjectMapper objectMapper = ObjectMapperFactory.get();
               metricRegistryJson = null;

               try {
                  if (this.metricsForRetry != null) {
                     metricRegistryJson = (MetricRegistryJson)objectMapper.readValue(this.metricsForRetry, MetricRegistryJson.class);
                     runner.updateMetrics(metricRegistryJson);
                     this.observerRunnable.setMetricRegistryJson(metricRegistryJson);
                  }
               } catch (IOException var28) {
                  LOG.warn("Error while serializing slave metrics: , {}", var28.toString(), var28);
               }

               this.isRetrying = false;
            }

            if (pipelineConfigBean.rateLimit > 0L) {
               runner.setRateLimit(pipelineConfigBean.rateLimit);
            }

            ProductionPipelineBuilder builder = (ProductionPipelineBuilder)objectGraph.get(ProductionPipelineBuilder.class);
            this.registerEmailNotifierIfRequired(pipelineConfigBean, this.getName(), pipelineConfiguration.getTitle(), this.getRev());
            this.registerWebhookNotifierIfRequired(pipelineConfigBean, this.getName(), pipelineConfiguration.getTitle(), this.getRev());
            productionObserver.setObserveRequests(productionObserveRequests);
            runner.setObserveRequests(productionObserveRequests);
            runner.setStatsAggregatorRequests(statsQueue);
            runner.setDeliveryGuarantee(pipelineConfigBean.deliveryGuarantee);
            this.prodPipeline = builder.build(runningUser, pipelineConfiguration, this.getState().getTimeStamp(), context.getInterceptorConfigurations(), context.getRuntimeParameters(), this.getConnections());
            this.prodPipeline.registerStatusListener(this);
            metricRegistryJson = null;
            this.metricsEventRunnable.setStatsQueue(statsQueue);
            this.metricsEventRunnable.setPipelineConfiguration(pipelineConfiguration);
            int refreshInterval = this.getConfiguration().get("ui.refresh.interval.ms", 2000);
            if (refreshInterval > 0) {
               ScheduledFuture metricsFuture = this.runnerExecutor.scheduleAtFixedRate(this.metricsEventRunnable, 0L, (long)this.metricsEventRunnable.getScheduledDelay(), TimeUnit.MILLISECONDS);
               taskBuilder.add(metricsFuture);
            }

            rulesConfigLoader.setStatsQueue(statsQueue);

            try {
               rulesConfigLoader.load(productionObserver);
            } catch (InterruptedException var27) {
               throw new PipelineRuntimeException(ContainerError.CONTAINER_0403, new Object[]{this.getName(), var27.toString(), var27});
            }

            ScheduledFuture configLoaderFuture = this.runnerExecutor.scheduleWithFixedDelay(rulesConfigLoaderRunnable, 1L, 2L, TimeUnit.SECONDS);
            taskBuilder.add(configLoaderFuture);
            ScheduledFuture metricObserverFuture = this.runnerExecutor.scheduleWithFixedDelay(metricObserverRunnable, 1L, 2L, TimeUnit.SECONDS);
            taskBuilder.add(metricObserverFuture);
            if (pipelineConfigBean.runnerIdleTIme > 0L) {
               ProduceEmptyBatchesForIdleRunnersRunnable idleRunnersRunnable = new ProduceEmptyBatchesForIdleRunnersRunnable(runner, pipelineConfigBean.runnerIdleTIme * 1000L);
               long period = pipelineConfigBean.runnerIdleTIme * 1000L / 10L;
               ScheduledFuture idleRunnersFuture = this.runnerExecutor.scheduleWithFixedDelay(idleRunnersRunnable, period, period, TimeUnit.MILLISECONDS);
               taskBuilder.add(idleRunnersFuture);
            }

            this.observerRunnable.setRequestQueue(productionObserveRequests);
            this.observerRunnable.setStatsQueue(statsQueue);
            Future observerFuture = this.runnerExecutor.submit(this.observerRunnable);
            taskBuilder.add(observerFuture);
            this.pipelineRunnable = new ProductionPipelineRunnable(this.threadHealthReporter, this, this.prodPipeline, this.getName(), this.getRev(), taskBuilder.build());
         } catch (Exception var29) {
            this.setStateTransition(context.getUser(), PipelineStatus.START_ERROR, var29.toString(), null);
            throw var29;
         }

      }
   }

   public void startAndCaptureSnapshot(Runner.StartPipelineContext context, String snapshotName, String snapshotLabel, int batches, int batchSize) throws PipelineException {
      this.checkStatusTransition(PipelineStatus.RUNNING);
      this.startAndCaptureSnapshotInternal(context, snapshotName, snapshotLabel, batches, batchSize);
   }

   private void startAndCaptureSnapshotInternal(Runner.StartPipelineContext context, String snapshotName, String snapshotLabel, int batches, int batchSize) throws PipelineException {
      this.startPipeline(context);

      try {
         this.captureSnapshot(context.getUser(), snapshotName, snapshotLabel, batches, batchSize, false);
      } catch (Exception var7) {
         LOG.error("Can't start and get snapshot for pipeline {}: {}", new Object[]{this.getName(), var7.toString(), var7});
         this.setStateTransition(context.getUser(), PipelineStatus.START_ERROR, var7.toString(), null);
         throw var7;
      }

      LOG.debug("Starting the runnable for pipeline {} {}", this.getName(), this.getRev());
      if (!this.pipelineRunnable.isStopped()) {
         this.pipelineRunnable.run();
      }

   }

   private boolean isStatsAggregationEnabled(PipelineConfiguration pipelineConfiguration) throws PipelineStoreException {
      boolean isEnabled = false;
      StageConfiguration statsAggregatorStage = pipelineConfiguration.getStatsAggregatorStage();
      if (statsAggregatorStage != null && !statsAggregatorStage.getStageName().equals("com_streamsets_pipeline_stage_destination_devnull_StatsNullDTarget") && !statsAggregatorStage.getStageName().equals("com_streamsets_pipeline_stage_destination_devnull_StatsDpmDirectlyDTarget") && pipelineConfiguration.getMetadata() != null) {
         isEnabled = true;
      }

      return isEnabled && this.isRemotePipeline();
   }

   private void stopPipeline(boolean sdcShutting) throws PipelineException {
      if (this.pipelineRunnable != null && !this.pipelineRunnable.isStopped()) {
         LOG.info("Stopping pipeline {} {}", this.pipelineRunnable.getName(), this.pipelineRunnable.getRev());
         this.pipelineRunnable.stop(sdcShutting);
         this.pipelineRunnable = null;
      }

      if (this.metricsEventRunnable != null) {
         this.metricsEventRunnable.onStopOrFinishPipeline();
         this.metricsEventRunnable = null;
      }

      if (this.threadHealthReporter != null) {
         this.threadHealthReporter.destroy();
         this.threadHealthReporter = null;
      }

   }

   public void close() {
      this.isClosed = true;
   }

   public Pipeline getPipeline() {
      return this.prodPipeline != null ? this.prodPipeline.getPipeline() : null;
   }

   public Collection getSlaveCallbackList(CallbackObjectType callbackObjectType) {
      throw new UnsupportedOperationException("This method is only supported in Cluster Runner");
   }

   public Map updateSlaveCallbackInfo(CallbackInfo callbackInfo) {
      throw new UnsupportedOperationException("This method is only supported in Cluster Runner");
   }

   public String getToken() {
      return this.token;
   }

   public int getRunnerCount() {
      return this.prodPipeline != null ? this.prodPipeline.getPipeline().getNumOfRunners() : 0;
   }

   public Runner getDelegatingRunner() {
      return null;
   }

   private PipelineConfiguration getPipelineConfigurationIfExists(String user) {
      PipelineConfiguration pc;
      try {
         pc = this.getPipeline() != null ? this.getPipeline().getPipelineConf() : null;
         pc = pc != null ? pc : this.getPipelineConfiguration(user);
      } catch (PipelineException var4) {
         pc = null;
      }

      return pc;
   }

   private static int getNumBatches() {
      String sNumBatches = System.getenv("snapshot.num.batches");
      return null != sNumBatches && sNumBatches.matches("\\d+") ? Integer.parseInt(sNumBatches) : 1;
   }

   private static int getBatchSize() {
      String sBatchSize = System.getenv("snapshot.batch.size");
      return null != sBatchSize && sBatchSize.matches("\\d+") ? Integer.parseInt(sBatchSize) : 10;
   }

   static {
      RESET_OFFSET_DISALLOWED_STATUSES = ImmutableList.of(PipelineStatus.CONNECTING, PipelineStatus.DISCONNECTING, PipelineStatus.FINISHING, PipelineStatus.RETRY, PipelineStatus.RUNNING, PipelineStatus.STARTING, PipelineStatus.STOPPING);
      FORCE_QUIT_ALLOWED_STATES = ImmutableSet.of(PipelineStatus.STOPPING, PipelineStatus.STOPPING_ERROR, PipelineStatus.STARTING_ERROR, PipelineStatus.RUNNING_ERROR, PipelineStatus.FINISHING);
      VALID_TRANSITIONS = (new ImmutableMap.Builder()).put(PipelineStatus.EDITED, ImmutableSet.of(PipelineStatus.STARTING)).put(PipelineStatus.STARTING, ImmutableSet.of(PipelineStatus.START_ERROR, PipelineStatus.STARTING_ERROR, PipelineStatus.RUNNING, PipelineStatus.DISCONNECTING, PipelineStatus.STOPPING)).put(PipelineStatus.STARTING_ERROR, ImmutableSet.of(PipelineStatus.START_ERROR, PipelineStatus.STOPPING_ERROR, PipelineStatus.RETRY)).put(PipelineStatus.START_ERROR, ImmutableSet.of(PipelineStatus.STARTING)).put(PipelineStatus.RUNNING, ImmutableSet.of(PipelineStatus.RUNNING_ERROR, PipelineStatus.FINISHING, PipelineStatus.STOPPING, PipelineStatus.DISCONNECTING)).put(PipelineStatus.RUNNING_ERROR, ImmutableSet.of(PipelineStatus.RETRY, PipelineStatus.STOPPING_ERROR, PipelineStatus.RUN_ERROR)).put(PipelineStatus.RETRY, ImmutableSet.of(PipelineStatus.STARTING, PipelineStatus.STOPPING, PipelineStatus.DISCONNECTING)).put(PipelineStatus.RUN_ERROR, ImmutableSet.of(PipelineStatus.STARTING)).put(PipelineStatus.STOPPING_ERROR, ImmutableSet.of(PipelineStatus.START_ERROR, PipelineStatus.RUN_ERROR, PipelineStatus.STOP_ERROR, PipelineStatus.RETRY)).put(PipelineStatus.STOP_ERROR, ImmutableSet.of(PipelineStatus.STARTING)).put(PipelineStatus.FINISHING, ImmutableSet.of(PipelineStatus.FINISHED, PipelineStatus.STOPPING_ERROR)).put(PipelineStatus.STOPPING, ImmutableSet.of(PipelineStatus.STOPPED, PipelineStatus.STOPPING_ERROR)).put(PipelineStatus.FINISHED, ImmutableSet.of(PipelineStatus.STARTING)).put(PipelineStatus.STOPPED, ImmutableSet.of(PipelineStatus.STARTING)).put(PipelineStatus.DISCONNECTING, ImmutableSet.of(PipelineStatus.DISCONNECTED)).put(PipelineStatus.DISCONNECTED, ImmutableSet.of(PipelineStatus.CONNECTING, PipelineStatus.STARTING, PipelineStatus.RETRY, PipelineStatus.STOPPED)).put(PipelineStatus.CONNECTING, ImmutableSet.of(PipelineStatus.STARTING, PipelineStatus.DISCONNECTING, PipelineStatus.RETRY)).build();
   }
}
