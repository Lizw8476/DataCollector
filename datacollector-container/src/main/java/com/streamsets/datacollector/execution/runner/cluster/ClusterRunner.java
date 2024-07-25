package com.streamsets.datacollector.execution.runner.cluster;

import com.codahale.metrics.MetricRegistry;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Optional;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.google.common.io.Files;
import com.streamsets.datacollector.blobstore.BlobStoreTask;
import com.streamsets.datacollector.bundles.SupportBundleManager;
import com.streamsets.datacollector.callback.CallbackInfo;
import com.streamsets.datacollector.callback.CallbackObjectType;
import com.streamsets.datacollector.cluster.ApplicationState;
import com.streamsets.datacollector.cluster.ClusterPipelineStatus;
import com.streamsets.datacollector.config.InterceptorDefinition;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.RuleDefinitions;
import com.streamsets.datacollector.config.StageConfiguration;
import com.streamsets.datacollector.creation.PipelineBeanCreator;
import com.streamsets.datacollector.creation.PipelineConfigBean;
import com.streamsets.datacollector.el.JobEL;
import com.streamsets.datacollector.el.PipelineEL;
import com.streamsets.datacollector.execution.AbstractRunner;
import com.streamsets.datacollector.execution.EventListenerManager;
import com.streamsets.datacollector.execution.PipelineState;
import com.streamsets.datacollector.execution.PipelineStateStore;
import com.streamsets.datacollector.execution.PipelineStatus;
import com.streamsets.datacollector.execution.Runner;
import com.streamsets.datacollector.execution.Snapshot;
import com.streamsets.datacollector.execution.SnapshotStore;
import com.streamsets.datacollector.execution.cluster.ClusterHelper;
import com.streamsets.datacollector.execution.metrics.MetricsEventRunnable;
import com.streamsets.datacollector.execution.runner.RetryUtils;
import com.streamsets.datacollector.execution.runner.common.PipelineRunnerException;
import com.streamsets.datacollector.execution.runner.common.PipelineStopReason;
import com.streamsets.datacollector.execution.runner.common.ProductionPipeline;
import com.streamsets.datacollector.execution.runner.common.ProductionPipelineBuilder;
import com.streamsets.datacollector.execution.runner.common.ProductionPipelineRunner;
import com.streamsets.datacollector.execution.runner.common.ThreadHealthReporter;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.lineage.LineagePublisherTask;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.restapi.bean.IssuesJson;
import com.streamsets.datacollector.runner.InterceptorCreatorContextBuilder;
import com.streamsets.datacollector.runner.Observer;
import com.streamsets.datacollector.runner.Pipeline;
import com.streamsets.datacollector.runner.PipelineRuntimeException;
import com.streamsets.datacollector.runner.UserContext;
import com.streamsets.datacollector.runner.production.OffsetFileUtil;
import com.streamsets.datacollector.runner.production.SourceOffset;
import com.streamsets.datacollector.security.SecurityConfiguration;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.store.*;
import com.streamsets.datacollector.usagestats.StatsCollector;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.datacollector.validation.Issue;
import com.streamsets.datacollector.validation.Issues;
import com.streamsets.datacollector.validation.ValidationError;
import com.streamsets.dc.execution.manager.standalone.ResourceManager;
import com.streamsets.dc.execution.manager.standalone.ThreadUsage;
import com.streamsets.lib.security.acl.dto.Acl;
import com.streamsets.pipeline.api.*;
import com.streamsets.pipeline.api.impl.ClusterSource;
import com.streamsets.pipeline.api.impl.PipelineUtils;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.interceptor.InterceptorCreator;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import dagger.ObjectGraph;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import javax.inject.Inject;
import javax.inject.Named;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ClusterRunner extends AbstractRunner {
   private static final Logger LOG = LoggerFactory.getLogger(ClusterRunner.class);
   static final String APPLICATION_STATE = "cluster.application.state";
   private static final String APPLICATION_STATE_START_TIME = "cluster.application.startTime";
   static final String SLAVE_ERROR_ATTRIBUTE = "cluster.slave.error";
   private static final String CONSTANTS_CONFIG_NAME = "constants";
   private static final String KEY = "key";
   private static final String VALUE = "value";
   @Inject
   @Named("runnerExecutor")
   SafeScheduledExecutorService runnerExecutor;
   @Inject
   ResourceManager resourceManager;
   @Inject
   SlaveCallbackManager slaveCallbackManager;
   @Inject
   BlobStoreTask blobStoreTask;
   @Inject
   LineagePublisherTask lineagePublisherTask;
   @Inject
   SupportBundleManager supportBundleManager;
   @Inject
   StatsCollector statsCollector;
   private String pipelineTitle = null;
   private ObjectGraph objectGraph;
   private ClusterHelper clusterHelper;
   private final File tempDir;
   private static final long SUBMIT_TIMEOUT_SECS = 120L;
   private ScheduledFuture managerRunnableFuture;
   private ScheduledFuture metricRunnableFuture;
   private volatile boolean isClosed;
   private ScheduledFuture updateCheckerFuture;
   private MetricsEventRunnable metricsEventRunnable;
   private PipelineConfiguration pipelineConf;
   private int maxRetries;
   private boolean shouldRetry;
   private ScheduledFuture retryFuture;
   private long rateLimit = -1L;
   private static final Map VALID_TRANSITIONS;

   @VisibleForTesting
   ClusterRunner(String name, String rev, RuntimeInfo runtimeInfo, BuildInfo buildInfo, Configuration configuration, PipelineStoreTask pipelineStore, FragmentStoreTask fragmentStore, PipelineStateStore pipelineStateStore, StageLibraryTask stageLibrary, SafeScheduledExecutorService executorService, ClusterHelper clusterHelper, ResourceManager resourceManager, EventListenerManager eventListenerManager, String sdcToken, AclStoreTask aclStoreTask, StatsCollector statsCollector) {
      super(name, rev, runtimeInfo, buildInfo, configuration, pipelineStateStore, pipelineStore, fragmentStore, stageLibrary, eventListenerManager, aclStoreTask);
      PipelineBeanCreator.prepareForConnections(this.getConfiguration(), this.getRuntimeInfo());
      this.runnerExecutor = executorService;
      this.tempDir = Files.createTempDir();
      if (clusterHelper == null) {
         this.clusterHelper = new ClusterHelper(runtimeInfo, null, this.tempDir, configuration, stageLibrary);
      } else {
         this.clusterHelper = clusterHelper;
      }

      this.resourceManager = resourceManager;
      this.slaveCallbackManager = new SlaveCallbackManager();
      this.slaveCallbackManager.setClusterToken(sdcToken);
      this.statsCollector = statsCollector;
   }

   public ClusterRunner(String name, String rev, ObjectGraph objectGraph) {
      super(name, rev);
      this.objectGraph = objectGraph;
      this.objectGraph.inject(this);
      PipelineBeanCreator.prepareForConnections(this.getConfiguration(), this.getRuntimeInfo());
      this.tempDir = new File(Files.createTempDir(), PipelineUtils.escapedPipelineName(Utils.format("cluster-pipeline-{}-{}", new Object[]{name, rev})));
      FileUtils.deleteQuietly(this.tempDir);
      if (!this.tempDir.mkdirs()) {
         throw new IllegalStateException(Utils.format("Could not create temp directory: {}", new Object[]{this.tempDir}));
      } else {
         this.clusterHelper = new ClusterHelper(this.getRuntimeInfo(), new SecurityConfiguration(this.getRuntimeInfo(), this.getConfiguration()), this.tempDir, this.getConfiguration(), this.getStageLibrary());
         if (this.getConfiguration().get("ui.refresh.interval.ms", 2000) > 0) {
            this.metricsEventRunnable = (MetricsEventRunnable)this.objectGraph.get(MetricsEventRunnable.class);
         }

         try {
            if (this.getState().getExecutionMode() == ExecutionMode.CLUSTER) {
               String sourceName = null;
               PipelineConfiguration pipelineConf = this.getPipelineConf(name, rev, null);
               Iterator var6 = pipelineConf.getStages().iterator();

               while(var6.hasNext()) {
                  StageConfiguration stageConf = (StageConfiguration)var6.next();
                  if (stageConf.getInputLanes().isEmpty()) {
                     sourceName = stageConf.getStageName();
                     break;
                  }
               }

               Utils.checkNotNull(sourceName, "Source name should not be null");
               String msg;
               ExecutionMode executionMode;
               if (sourceName.contains("ClusterHdfsDSource")) {
                  msg = "Upgrading execution mode to " + ExecutionMode.CLUSTER_BATCH + " from " + ExecutionMode.CLUSTER;
                  executionMode = ExecutionMode.CLUSTER_BATCH;
               } else {
                  msg = "Upgrading execution mode to " + ExecutionMode.CLUSTER_YARN_STREAMING + " from " + ExecutionMode.CLUSTER;
                  executionMode = ExecutionMode.CLUSTER_YARN_STREAMING;
               }

               PipelineState currentState = this.getState();
               this.getPipelineStateStore().saveState(currentState.getUser(), name, rev, currentState.getStatus(), msg, currentState.getAttributes(), executionMode, currentState.getMetrics(), currentState.getRetryAttempt(), currentState.getNextRetryTimeStamp());
            }

         } catch (PipelineException var9) {
            throw new RuntimeException("Error while accessing Pipeline State: " + var9, var9);
         }
      }
   }

   public void prepareForDataCollectorStart(String user, List groups) throws PipelineStoreException, PipelineRunnerException {
      PipelineStatus status = this.getState().getStatus();
      LOG.info("Pipeline '{}::{}' has status: '{}'", new Object[]{this.getName(), this.getRev(), status});
      String msg;
      switch (status) {
         case STARTING:
            msg = "Pipeline was in STARTING state, setting it to DISCONNECTED";
            break;
         case RETRY:
            msg = "Pipeline was in RETRY state, setting it to DISCONNECTING";
            break;
         case CONNECTING:
            msg = "Pipeline was in CONNECTING state, setting it to DISCONNECTED";
            break;
         case RUNNING:
            msg = "Pipeline was in RUNNING state, setting it to DISCONNECTED";
            break;
         case CONNECT_ERROR:
            msg = "Pipeline was in CONNECT_ERROR state, setting it to DISCONNECTED";
            break;
         case STOPPING:
            msg = "Pipeline was in STOPPING state, setting it to DISCONNECTED";
            break;
         case DISCONNECTED:
         case EDITED:
         case FINISHED:
         case KILLED:
         case START_ERROR:
         case STOPPED:
            return;
         default:
            throw new IllegalStateException(Utils.format("Pipeline in undefined state: '{}'", new Object[]{status}));
      }

      LOG.debug(msg);
      this.loadStartPipelineContextFromState(user, groups);
      this.setStateTransition(user, PipelineStatus.DISCONNECTED, msg);
   }

   public void onDataCollectorStart(String user, List groups) throws PipelineException {
      PipelineStatus status = this.getState().getStatus();
      LOG.info("Pipeline '{}::{}' has status: '{}'", new Object[]{this.getName(), this.getRev(), status});
      if (status == PipelineStatus.DISCONNECTED) {
         String msg = "Pipeline was in DISCONNECTED state, changing it to CONNECTING";
         LOG.debug(msg);
         this.loadStartPipelineContextFromState(user, groups);
         this.setStateTransition(user, PipelineStatus.CONNECTING, msg);
         this.connectOrStart(this.getStartPipelineContext());
      } else {
         LOG.error("Pipeline has unexpected status: '{}' on data collector start", status);
      }

   }

   public String getPipelineTitle() throws PipelineException {
      if (this.pipelineTitle == null) {
         PipelineInfo pipelineInfo = this.getPipelineStore().getInfo(this.getName());
         this.pipelineTitle = pipelineInfo.getTitle();
      }

      return this.pipelineTitle;
   }

   public void resetOffset(String user) {
      throw new UnsupportedOperationException();
   }

   public SourceOffset getCommittedOffsets() {
      throw new UnsupportedOperationException();
   }

   public void updateCommittedOffsets(SourceOffset sourceOffset) {
      throw new UnsupportedOperationException();
   }

   public void onDataCollectorStop(String user) throws PipelineException {
      this.stopPipeline(user, true);
   }

   public synchronized void stop(String user) throws PipelineException {
      this.checkStatusTransition(PipelineStatus.STOPPED);
      this.stopPipeline(user, false);
   }

   public synchronized void forceQuit(String user) throws PipelineStoreException, PipelineRunnerException, PipelineRuntimeException {
      throw new UnsupportedOperationException("ForceQuit is not supported in Cluster mode");
   }

   private synchronized void stopPipeline(String user, boolean isNodeShuttingDown) throws PipelineException {
      try {
         if (isNodeShuttingDown) {
            if (this.getState().getStatus() == PipelineStatus.RETRY) {
               this.retryFuture.cancel(true);
            }

            this.setStateTransition(user, PipelineStatus.DISCONNECTED, "Node is shutting down, disconnecting from the pipeline in " + this.getState().getExecutionMode() + " mode");
         } else {
            ApplicationState appState = new ApplicationState((Map)this.getState().getAttributes().get("cluster.application.state"));
            PipelineConfigBean pipelineConfigBean = PipelineBeanCreator.get().create(this.getPipelineConfiguration(user), new ArrayList(), this.getStartPipelineContext().getRuntimeParameters(), user, this.getConnections());
            this.stop(user, appState, this.pipelineConf, pipelineConfigBean);
         }
      } finally {
         this.cancelRunnable();
      }

   }

   private Map getAttributes() throws PipelineStoreException {
      return this.getState().getAttributes();
   }

   private void connectOrStart(Runner.StartPipelineContext context) throws PipelineException {
      Map attributes = new HashMap();
      attributes.putAll(this.getAttributes());
      ApplicationState appState = new ApplicationState((Map)attributes.get("cluster.application.state"));
      if (appState.getAppId() == null && appState.getEmrConfig() == null) {
         this.retryOrStart(context);
      } else {
         try {
            this.slaveCallbackManager.setClusterToken(appState.getSdcToken());
            this.pipelineConf = this.getPipelineConf(this.getName(), this.getRev(), context.getUser());
         } catch (PipelineStoreException | PipelineRunnerException var5) {
            this.setStateTransition(context.getUser(), PipelineStatus.CONNECT_ERROR, var5.toString(), attributes);
            throw var5;
         }

         PipelineConfigBean pipelineConfigBean = PipelineBeanCreator.get().create(this.pipelineConf, new ArrayList(), this.getStartPipelineContext().getRuntimeParameters(), context.getUser(), this.getConnections());
         this.connect(context.getUser(), appState, this.pipelineConf, pipelineConfigBean);
         if (this.getState().getStatus().isActive()) {
            this.scheduleRunnable(context.getUser(), this.pipelineConf, pipelineConfigBean);
         }
      }

   }

   private void retryOrStart(Runner.StartPipelineContext context) throws PipelineException {
      PipelineState pipelineState = this.getState();
      if (pipelineState.getRetryAttempt() == 0) {
         this.prepareForStartInternal(context);
         this.startInternal(context);
      } else {
         this.setStateTransition(context.getUser(), PipelineStatus.RETRY, "Changing the state to RETRY on startup");
      }

   }

   public void prepareForStart(Runner.StartPipelineContext context) throws PipelineStoreException, PipelineRunnerException {
      this.checkStatusTransition(PipelineStatus.STARTING);
      this.prepareForStartInternal(context);
   }

   private void prepareForStartInternal(Runner.StartPipelineContext context) throws PipelineStoreException, PipelineRunnerException {
      if (!this.resourceManager.requestRunnerResources(ThreadUsage.CLUSTER)) {
         throw new PipelineRunnerException(ContainerError.CONTAINER_0166, new Object[]{this.getName()});
      } else {
         LOG.info("Preparing to start pipeline '{}::{}'", this.getName(), this.getRev());
         this.setStartPipelineContext(context);
         this.setStateTransition(context.getUser(), PipelineStatus.STARTING, "Starting pipeline in " + this.getState().getExecutionMode() + " mode");
      }
   }

   public void prepareForStop(String user) throws PipelineStoreException, PipelineRunnerException {
      LOG.info("Preparing to stop pipeline '{}::{}'", this.getName(), this.getRev());
      this.checkStatusTransition(PipelineStatus.STOPPING);
      if (this.getState().getStatus() == PipelineStatus.RETRY) {
         this.retryFuture.cancel(true);
         this.setStateTransition(user, PipelineStatus.STOPPING, null);
         this.setStateTransition(user, PipelineStatus.STOPPED, "Stopped while the pipeline was in RETRY state");
      } else {
         this.setStateTransition(user, PipelineStatus.STOPPING, "Stopping pipeline in " + this.getState().getExecutionMode() + " mode");
      }

   }

   public synchronized void start(Runner.StartPipelineContext context) throws PipelineException {
      this.checkStatusTransition(PipelineStatus.RUNNING);
      this.startInternal(context);
   }

   private synchronized void startInternal(Runner.StartPipelineContext context) throws PipelineException {
      try {
         Utils.checkState(!this.isClosed, Utils.formatL("Cannot start the pipeline '{}::{}' as the runner is already closed", new Object[]{this.getName(), this.getRev()}));
         ExecutionMode executionMode = this.getState().getExecutionMode();
         if (executionMode != ExecutionMode.CLUSTER_BATCH && executionMode != ExecutionMode.CLUSTER_YARN_STREAMING && executionMode != ExecutionMode.EMR_BATCH) {
            throw new PipelineRunnerException(ValidationError.VALIDATION_0073, new Object[0]);
         } else {
            this.setStartPipelineContext(context);
            LOG.debug("State of pipeline for '{}::{}' is '{}' ", new Object[]{this.getName(), this.getRev(), this.getState()});
            this.pipelineConf = this.getPipelineConf(this.getName(), this.getRev(), context.getUser());
            if (context.getRuntimeParameters() != null) {
               List<Config> pipelineConfiguration = this.pipelineConf.getConfiguration();
               pipelineConfiguration.forEach((config) -> {
                  if (config.getName().equals("constants")) {
                     List parameters = (List)config.getValue();
                     Iterator var3 = parameters.iterator();

                     while(var3.hasNext()) {
                        Map parameter = (Map)var3.next();
                        String key = (String)parameter.get("key");
                        if (context.getRuntimeParameters().containsKey(key)) {
                           parameter.put("value", context.getRuntimeParameters().get(key));
                        }
                     }
                  }

               });
            }

            this.pipelineConf.setTestOriginStage(null);
            UserContext runningUser = new UserContext(context.getUser(), this.getRuntimeInfo().isDPMEnabled(), this.getConfiguration().get("dpm.alias.name.enabled", false), context.getGroups(), context.getEmail());
            PipelineEL.setConstantsInContext(this.pipelineConf, runningUser, this.getState().getTimeStamp());
            PipelineConfigBean pipelineConfigBean = PipelineBeanCreator.get().create(this.pipelineConf, new ArrayList(), this.getStartPipelineContext().getRuntimeParameters(), runningUser.getUser(), this.getConnections());
            if (pipelineConfigBean != null) {
               JobEL.setConstantsInContext(pipelineConfigBean.constants);
            }

            InterceptorCreatorContextBuilder contextBuilder = new InterceptorCreatorContextBuilder(this.blobStoreTask, this.getConfiguration(), context.getInterceptorConfigurations());
            ClusterSourceInfo sourceInfo = this.getClusterSourceInfo(context, this.getName(), this.getRev(), this.pipelineConf);
            List listOfResources = new ArrayList();
            ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
            Iterator var9 = this.getStageLibrary().getInterceptorDefinitions().iterator();

            while(var9.hasNext()) {
               InterceptorDefinition def = (InterceptorDefinition)var9.next();
               String className = def.getKlass().getName();
               String stageLib = def.getLibraryDefinition().getName();

               try {
                  Thread.currentThread().setContextClassLoader(def.getStageClassLoader());
                  InterceptorCreator creator = (InterceptorCreator)def.getDefaultCreator().newInstance();
                  listOfResources.addAll(creator.blobStoreResource(contextBuilder.buildBaseContext(stageLib, className)));
               } catch (InstantiationException | IllegalAccessException var18) {
                  throw new RuntimeException("Error while getting BlobStore resource from Interceptor ", var18);
               } finally {
                  Thread.currentThread().setContextClassLoader(classLoader);
               }
            }

            List files = null;
            if (!listOfResources.isEmpty()) {
               files = new ArrayList();
               Iterator var23 = listOfResources.iterator();

               while(var23.hasNext()) {
                  BlobStoreDef def = (BlobStoreDef)var23.next();
                  long version = this.blobStoreTask.latestVersion(def.getNamespace(), def.getId());
                  files.add(this.blobStoreTask.retrieveContentFileName(def.getNamespace(), def.getId(), version));
               }

               files.add("metadata.json");
               if (LOG.isDebugEnabled()) {
                  LOG.debug("Ship BlobStore Resources: {}", String.join(",", files));
               }
            }

            this.doStart(context.getUser(), this.pipelineConf, sourceInfo, this.getAcl(this.getName()), context.getRuntimeParameters(), contextBuilder, files);
         }
      } catch (Exception var20) {
         this.setStateTransition(context.getUser(), PipelineStatus.START_ERROR, var20.toString(), this.getAttributes());
         throw var20;
      }
   }

   public void startAndCaptureSnapshot(Runner.StartPipelineContext context, String snapshotName, String snapshotLabel, int batches, int batchSize) throws PipelineException {
      this.setStateTransition(context.getUser(), PipelineStatus.START_ERROR, "Cluster mode does not support snapshots.", this.getAttributes());
   }

   public String captureSnapshot(String runner, String name, String label, int batches, int batchSize) {
      throw new UnsupportedOperationException();
   }

   public String updateSnapshotLabel(String snapshotName, String snapshotLabel) {
      throw new UnsupportedOperationException();
   }

   public Snapshot getSnapshot(String id) {
      throw new UnsupportedOperationException();
   }

   public List getSnapshotsInfo() {
      return Collections.emptyList();
   }

   public void deleteSnapshot(String id) {
      throw new UnsupportedOperationException();
   }

   public Object getMetrics() {
      return this.metricsEventRunnable != null ? this.metricsEventRunnable.getAggregatedMetrics() : null;
   }

   public List getErrorRecords(String stage, int max) {
      throw new UnsupportedOperationException();
   }

   public List getErrorMessages(String stage, int max) {
      throw new UnsupportedOperationException();
   }

   public List getSampledRecords(String sampleId, int max) {
      throw new UnsupportedOperationException();
   }

   public Collection getSlaveCallbackList(CallbackObjectType callbackObjectType) {
      return this.slaveCallbackManager.getSlaveCallbackList(callbackObjectType);
   }

   public boolean deleteAlert(String alertId) {
      throw new UnsupportedOperationException();
   }

   public List getAlerts() {
      return Collections.emptyList();
   }

   public void close() {
      this.isClosed = true;
   }

   private void setStateTransition(String user, PipelineStatus toStatus, String message) throws PipelineStoreException, PipelineRunnerException {
      Map attributes = this.createStateAttributes();
      attributes.putAll(this.getAttributes());
      this.setStateTransition(user, toStatus, message, attributes);
   }

   @VisibleForTesting
   void setStateTransition(String user, PipelineStatus toStatus, String message, Map attributes) throws PipelineStoreException, PipelineRunnerException {
      Utils.checkState(attributes != null, "Attributes cannot be set to null");
      PipelineState fromState = this.getState();
      if (fromState.getStatus() == toStatus && toStatus != PipelineStatus.STARTING) {
         LOG.debug("Ignoring status '{}' as this is same as current status", fromState.getStatus());
      } else {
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
            if (toStatus == PipelineStatus.RUN_ERROR) {
               this.handleErrorCallbackFromSlaves(attributes);
            }

            if (toStatus == PipelineStatus.RUN_ERROR && this.shouldRetry) {
               toStatus = PipelineStatus.RETRY;
               this.checkState(((Set)VALID_TRANSITIONS.get(fromState.getStatus())).contains(toStatus), ContainerError.CONTAINER_0102, fromState.getStatus(), toStatus);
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
               }
            } else if (!toStatus.isActive()) {
               retryAttempt = 0;
               nextRetryTimeStamp = 0L;
            }

            ObjectMapper objectMapper = ObjectMapperFactory.get();
            String metricsJSONStr = null;
            if (!toStatus.isActive() || toStatus == PipelineStatus.DISCONNECTED) {
               Object metrics = this.getMetrics();
               if (metrics != null) {
                  try {
                     metricsJSONStr = objectMapper.writer().writeValueAsString(metrics);
                  } catch (JsonProcessingException var16) {
                     throw new PipelineStoreException(ContainerError.CONTAINER_0210, new Object[]{var16.toString(), var16});
                  }
               }

               if (metricsJSONStr == null) {
                  metricsJSONStr = this.getState().getMetrics();
               }
            }

            pipelineState = this.getPipelineStateStore().saveState(user, this.getName(), this.getRev(), toStatus, message, attributes, this.getState().getExecutionMode(), metricsJSONStr, retryAttempt, nextRetryTimeStamp);
            if (toStatus == PipelineStatus.RETRY) {
               this.retryFuture = this.scheduleForRetries(this.runnerExecutor);
            }
         }

         this.statsCollector.pipelineStatusChanged(toStatus, this.pipelineConf, null);
         if (this.getEventListenerManager() != null) {
            this.getEventListenerManager().broadcastStateChange(fromState, pipelineState, ThreadUsage.CLUSTER, OffsetFileUtil.getOffsets(this.getRuntimeInfo(), this.getName(), this.getRev()));
         }
      }

   }

   @VisibleForTesting
   void handleErrorCallbackFromSlaves(Map attributes) {
      Set errorMessages = new HashSet();
      Iterator var3 = this.slaveCallbackManager.getSlaveCallbackList(CallbackObjectType.ERROR).iterator();

      while(var3.hasNext()) {
         CallbackInfo callbackInfo = (CallbackInfo)var3.next();
         String error = callbackInfo.getCallbackObject();
         if (errorMessages.add(error)) {
            LOG.error("Error in Slave Runner: {}", error);
         }
      }

      if (attributes != null) {
         attributes.put("cluster.slave.error", errorMessages);
      }

      this.slaveCallbackManager.clearSlaveList(CallbackObjectType.ERROR);
   }

   private void checkState(boolean expr, ContainerError error, Object... args) throws PipelineRunnerException {
      if (!expr) {
         throw new PipelineRunnerException(error, args);
      }
   }

   @VisibleForTesting
   void checkStatusTransition(PipelineStatus toStatus) throws PipelineStoreException, PipelineRunnerException {
      PipelineState fromState = this.getState();
      this.checkState(((Set)VALID_TRANSITIONS.get(fromState.getStatus())).contains(toStatus), ContainerError.CONTAINER_0102, fromState.getStatus(), toStatus);
   }

   public Map updateSlaveCallbackInfo(CallbackInfo callbackInfo) {
      return this.slaveCallbackManager.updateSlaveCallbackInfo(callbackInfo);
   }

   @VisibleForTesting
   ClusterSourceInfo getClusterSourceInfo(Runner.StartPipelineContext context, String name, String rev, PipelineConfiguration pipelineConf) throws PipelineRuntimeException, PipelineStoreException, PipelineRunnerException {
      ProductionPipeline p = this.createProductionPipeline(context, name, rev, pipelineConf);
      Pipeline pipeline = p.getPipeline();

      try {
         List issues = pipeline.init(false);
         if (!issues.isEmpty()) {
            PipelineRuntimeException e = new PipelineRuntimeException(ContainerError.CONTAINER_0800, new Object[]{issues.size(), ((Issue)issues.get(0)).getMessage()});
            Map attributes = new HashMap();
            attributes.putAll(this.getAttributes());
            attributes.put("issues", new IssuesJson(new Issues(issues)));
            this.setStateTransition(context.getUser(), PipelineStatus.START_ERROR, ((Issue)issues.get(0)).getMessage(), attributes);
            throw e;
         }
      } finally {
         pipeline.destroy(false, PipelineStopReason.UNUSED);
      }

      ProtoSource source = p.getPipeline().getSource();
      if (source instanceof ClusterSource) {
         ClusterSource clusterSource = (ClusterSource)source;

         try {
            int parallelism = clusterSource.getParallelism();
            if (parallelism < 1) {
               throw new PipelineRuntimeException(ContainerError.CONTAINER_0112, new Object[0]);
            } else {
               return new ClusterSourceInfo(parallelism, clusterSource.getConfigsToShip());
            }
         } catch (StageException | IOException var13) {
            throw new PipelineRuntimeException(ContainerError.CONTAINER_0117, new Object[]{var13.toString(), var13});
         }
      } else {
         throw new RuntimeException(Utils.format("Stage '{}' does not implement '{}'", new Object[]{source.getClass().getName(), ClusterSource.class.getName()}));
      }
   }

   private ProductionPipeline createProductionPipeline(Runner.StartPipelineContext context, String name, String rev, PipelineConfiguration pipelineConfiguration) throws PipelineStoreException, PipelineRuntimeException {
      ProductionPipelineRunner runner = new ProductionPipelineRunner(name, rev, this.supportBundleManager, this.getConfiguration(), this.getBuildInfo(), this.getRuntimeInfo(), new MetricRegistry(), null, null, this.statsCollector);
      if (this.rateLimit > 0L) {
         runner.setRateLimit(this.rateLimit);
      }

      ProductionPipelineBuilder builder = new ProductionPipelineBuilder(name, rev, this.getConfiguration(), this.getRuntimeInfo(), this.getBuildInfo(), this.getStageLibrary(), runner, null, this.blobStoreTask, this.lineagePublisherTask, this.statsCollector);
      return builder.build(new UserContext(context.getUser(), this.getRuntimeInfo().isDPMEnabled(), this.getConfiguration().get("dpm.alias.name.enabled", false), context.getGroups(), context.getEmail()), pipelineConfiguration, this.getState().getTimeStamp(), context.getInterceptorConfigurations(), null, this.getConnections());
   }

   @VisibleForTesting
   void connect(String user, ApplicationState appState, PipelineConfiguration pipelineConf, PipelineConfigBean pipelineConfigBean) throws PipelineStoreException, PipelineRunnerException {
      ClusterPipelineStatus clusterPipelineState = null;
      boolean connected = false;

      String msg;
      try {
         clusterPipelineState = this.clusterHelper.getStatus(appState, pipelineConf, pipelineConfigBean);
         connected = true;
      } catch (IOException var9) {
         msg = "IO Error while trying to check the status of pipeline: " + var9;
         LOG.error(msg, var9);
         this.setStateTransition(user, PipelineStatus.CONNECT_ERROR, msg);
      } catch (TimeoutException var10) {
         msg = "Timedout while trying to check the status of pipeline: " + var10;
         LOG.error(msg, var10);
         this.setStateTransition(user, PipelineStatus.CONNECT_ERROR, msg);
      } catch (Exception var11) {
         msg = "Error getting status of pipeline: " + var11;
         LOG.error(msg, var11);
         this.setStateTransition(user, PipelineStatus.CONNECT_ERROR, msg);
      }

      if (connected) {
         PipelineStatus pipelineStatus = this.getState().getStatus();
         if (clusterPipelineState == ClusterPipelineStatus.RUNNING) {
            msg = "Connected to pipeline in cluster mode";
            this.setStateTransition(user, PipelineStatus.RUNNING, msg);
         } else if (clusterPipelineState == ClusterPipelineStatus.FAILED) {
            msg = "Pipeline failed in cluster";
            LOG.debug(msg);
            this.postTerminate(user, appState, pipelineConf, pipelineConfigBean, pipelineStatus == PipelineStatus.STARTING ? PipelineStatus.START_ERROR : PipelineStatus.RUN_ERROR, msg);
         } else if (clusterPipelineState == ClusterPipelineStatus.KILLED) {
            msg = "Pipeline killed in cluster";
            LOG.debug(msg);
            this.postTerminate(user, appState, pipelineConf, pipelineConfigBean, pipelineStatus == PipelineStatus.STARTING ? PipelineStatus.START_ERROR : PipelineStatus.KILLED, msg);
         } else if (clusterPipelineState == ClusterPipelineStatus.SUCCEEDED) {
            msg = "Pipeline succeeded in cluster";
            LOG.debug(msg);
            this.postTerminate(user, appState, pipelineConf, pipelineConfigBean, PipelineStatus.FINISHED, msg);
         }
      }

   }

   private void postTerminate(String user, ApplicationState appState, PipelineConfiguration pipelineConfiguration, PipelineConfigBean pipelineConfigBean, PipelineStatus pipelineStatus, String msg) throws PipelineStoreException, PipelineRunnerException {
      LOG.info("Cleaning up application");

      try {
         this.clusterHelper.cleanUp(appState, pipelineConfiguration, pipelineConfigBean);
      } catch (StageException | IOException var9) {
         LOG.error("Error cleaning up application: {}", var9, var9);
      }

      Optional dirID = appState.getDirId();
      if (dirID.isPresent()) {
         this.deleteDir((String)dirID.get());
      }

      Map attributes = new HashMap();
      attributes.putAll(this.getAttributes());
      attributes.remove("cluster.application.state");
      attributes.remove("cluster.application.startTime");
      this.setStateTransition(user, pipelineStatus, msg, attributes);
   }

   private void deleteDir(String dirId) {
      File hostingDir = new File(this.getRuntimeInfo().getDataDir(), dirId);
      FileUtils.deleteQuietly(hostingDir);
   }

   private synchronized void doStart(String user, PipelineConfiguration pipelineConf, ClusterSourceInfo clusterSourceInfo, Acl acl, Map runtimeParameters, InterceptorCreatorContextBuilder interceptorCreatorContextBuilder, List blobStoreResources) throws PipelineStoreException, PipelineRunnerException {
      String msg;
      try {
         Utils.checkNotNull(pipelineConf, "PipelineConfiguration cannot be null");
         Utils.checkState(clusterSourceInfo.getParallelism() != 0, "Parallelism cannot be zero");
         if (this.metricsEventRunnable != null) {
            this.metricsEventRunnable.clearSlaveMetrics();
         }

         List errors = new ArrayList();
         PipelineConfigBean pipelineConfigBean = PipelineBeanCreator.get().create(pipelineConf, errors, runtimeParameters, user, this.getConnections());
         if (pipelineConfigBean == null) {
            throw new PipelineRunnerException(ContainerError.CONTAINER_0116, new Object[]{errors});
         }

         this.maxRetries = pipelineConfigBean.retryAttempts;
         this.shouldRetry = pipelineConfigBean.shouldRetry;
         this.rateLimit = pipelineConfigBean.rateLimit;
         this.registerEmailNotifierIfRequired(pipelineConfigBean, this.getName(), pipelineConf.getTitle(), this.getRev());
         this.registerWebhookNotifierIfRequired(pipelineConfigBean, this.getName(), pipelineConf.getTitle(), this.getRev());
         Map sourceInfo = new HashMap();
         File bootstrapDir = new File(this.getRuntimeInfo().getLibexecDir(), "bootstrap-libs");
         sourceInfo.put("num-executors", String.valueOf(clusterSourceInfo.getParallelism()));
         sourceInfo.put("cluster.pipeline.name", this.getName());
         sourceInfo.put("cluster.pipeline.title", pipelineConf.getTitle());
         sourceInfo.put("cluster.pipeline.rev", this.getRev());
         sourceInfo.put("cluster.pipeline.user", user);
         sourceInfo.put("cluster.pipeline.remote", String.valueOf(this.isRemotePipeline()));

         Map.Entry configsToShip;
         for(Iterator var13 = clusterSourceInfo.getConfigsToShip().entrySet().iterator(); var13.hasNext(); sourceInfo.put((String)configsToShip.getKey(), (String)configsToShip.getValue())) {
            configsToShip = (Map.Entry)var13.next();
            if (LOG.isTraceEnabled()) {
               LOG.trace("Config to ship {} = {}", configsToShip.getKey(), configsToShip.getValue());
            }
         }

         this.getRuntimeInfo().setAttribute("num-executors", clusterSourceInfo.getParallelism());
         this.slaveCallbackManager.clearSlaveList();
         ApplicationState applicationState = this.clusterHelper.submit(pipelineConf, pipelineConfigBean, this.getStageLibrary(), this.getCredentialStores(), new File(this.getRuntimeInfo().getConfigDir()), new File(this.getRuntimeInfo().getResourcesDir()), new File(this.getRuntimeInfo().getStaticWebDir()), bootstrapDir, sourceInfo, 120L, this.getRules(), acl, interceptorCreatorContextBuilder, blobStoreResources, user);
         Map attributes = this.createNewStateAttributes();
         attributes.putAll(this.getAttributes());
         attributes.put("cluster.application.state", applicationState.getMap());
         attributes.put("cluster.application.startTime", System.currentTimeMillis());
         this.slaveCallbackManager.setClusterToken(applicationState.getSdcToken());
         this.setStateTransition(user, applicationState.getAppId() == null ? PipelineStatus.STARTING : PipelineStatus.RUNNING, Utils.format("Pipeline in cluster is running ({})", new Object[]{applicationState.getAppId()}), attributes);
         this.scheduleRunnable(user, pipelineConf, pipelineConfigBean);
      } catch (IOException var15) {
         msg = "IO Error while trying to start the pipeline: " + var15;
         LOG.error(msg, var15);
         this.setStateTransition(user, PipelineStatus.START_ERROR, msg);
      } catch (TimeoutException var16) {
         msg = "Timedout while trying to start the pipeline: " + var16;
         LOG.error(msg, var16);
         this.setStateTransition(user, PipelineStatus.START_ERROR, msg);
      } catch (Exception var17) {
         msg = "Unexpected error starting pipeline: " + var17;
         LOG.error(msg, var17);
         this.setStateTransition(user, PipelineStatus.START_ERROR, msg);
      }

   }

   private void scheduleRunnable(String user, PipelineConfiguration pipelineConf, PipelineConfigBean pipelineConfigBean) {
      if (this.metricsEventRunnable != null) {
         this.metricRunnableFuture = this.runnerExecutor.scheduleAtFixedRate(this.metricsEventRunnable, 0L, (long)this.metricsEventRunnable.getScheduledDelay(), TimeUnit.MILLISECONDS);
      }

      this.managerRunnableFuture = this.runnerExecutor.scheduleAtFixedRate(new ManagerRunnable(this, pipelineConf, pipelineConfigBean, user), 0L, 30L, TimeUnit.SECONDS);
   }

   private void cancelRunnable() {
      if (this.metricRunnableFuture != null) {
         this.metricRunnableFuture.cancel(true);
         this.metricsEventRunnable.clearSlaveMetrics();
      }

      if (this.managerRunnableFuture != null) {
         this.managerRunnableFuture.cancel(false);
      }

   }

   private synchronized void stop(String user, ApplicationState applicationState, PipelineConfiguration pipelineConf, PipelineConfigBean pipelineConfigBean) throws PipelineStoreException, PipelineRunnerException {
      Utils.checkState(applicationState != null, "Application state cannot be null");
      boolean stopped = false;

      String msg;
      try {
         this.clusterHelper.kill(applicationState, pipelineConf, pipelineConfigBean);
         stopped = true;
      } catch (IOException var8) {
         msg = "IO Error while trying to stop the pipeline: " + var8;
         LOG.error(msg, var8);
         this.setStateTransition(user, PipelineStatus.CONNECT_ERROR, msg);
      } catch (TimeoutException var9) {
         msg = "Timedout while trying to stop the pipeline: " + var9;
         LOG.error(msg, var9);
         this.setStateTransition(user, PipelineStatus.CONNECT_ERROR, msg);
      } catch (Exception var10) {
         msg = "Unexpected error stopping pipeline: " + var10;
         LOG.error(msg, var10);
         this.setStateTransition(user, PipelineStatus.CONNECT_ERROR, msg);
      }

      if (stopped) {
         ApplicationState appState = new ApplicationState((Map)this.getState().getAttributes().get("cluster.application.state"));
         this.postTerminate(user, appState, pipelineConf, pipelineConfigBean, PipelineStatus.STOPPED, "Stopped cluster pipeline");
      }

   }

   RuleDefinitions getRules() throws PipelineException {
      return this.getPipelineStore().retrieveRules(this.getName(), this.getRev());
   }

   public String getToken() {
      return this.slaveCallbackManager.getClusterToken();
   }

   public int getRunnerCount() {
      return 1;
   }

   public Runner getDelegatingRunner() {
      return null;
   }

   static {
      VALID_TRANSITIONS = (new ImmutableMap.Builder()).put(PipelineStatus.EDITED, ImmutableSet.of(PipelineStatus.STARTING)).put(PipelineStatus.STARTING, ImmutableSet.of(PipelineStatus.START_ERROR, PipelineStatus.STARTING, PipelineStatus.RUNNING, PipelineStatus.STOPPING, PipelineStatus.DISCONNECTED, PipelineStatus.FINISHED, new PipelineStatus[0])).put(PipelineStatus.START_ERROR, ImmutableSet.of(PipelineStatus.STARTING)).put(PipelineStatus.RUNNING, ImmutableSet.of(PipelineStatus.CONNECT_ERROR, PipelineStatus.STOPPING, PipelineStatus.DISCONNECTED, PipelineStatus.FINISHED, PipelineStatus.KILLED, PipelineStatus.RUN_ERROR, new PipelineStatus[]{PipelineStatus.RETRY})).put(PipelineStatus.RUN_ERROR, ImmutableSet.of(PipelineStatus.STARTING)).put(PipelineStatus.RETRY, ImmutableSet.of(PipelineStatus.STARTING, PipelineStatus.STOPPING, PipelineStatus.DISCONNECTED, PipelineStatus.RUN_ERROR)).put(PipelineStatus.STOPPING, ImmutableSet.of(PipelineStatus.STOPPED, PipelineStatus.CONNECT_ERROR, PipelineStatus.DISCONNECTED)).put(PipelineStatus.FINISHED, ImmutableSet.of(PipelineStatus.STARTING)).put(PipelineStatus.STOPPED, ImmutableSet.of(PipelineStatus.STARTING)).put(PipelineStatus.KILLED, ImmutableSet.of(PipelineStatus.STARTING)).put(PipelineStatus.CONNECT_ERROR, ImmutableSet.of(PipelineStatus.RUNNING, PipelineStatus.STOPPING, PipelineStatus.DISCONNECTED, PipelineStatus.KILLED, PipelineStatus.FINISHED, PipelineStatus.RUN_ERROR, new PipelineStatus[]{PipelineStatus.RETRY})).put(PipelineStatus.DISCONNECTED, ImmutableSet.of(PipelineStatus.CONNECTING)).put(PipelineStatus.CONNECTING, ImmutableSet.of(PipelineStatus.STARTING, PipelineStatus.RUNNING, PipelineStatus.CONNECT_ERROR, PipelineStatus.RETRY, PipelineStatus.FINISHED, PipelineStatus.KILLED, new PipelineStatus[]{PipelineStatus.RUN_ERROR, PipelineStatus.DISCONNECTED})).build();
   }

   static class ClusterSourceInfo {
      private final int parallelism;
      private final Map configsToShip;

      ClusterSourceInfo(int parallelism, Map configsToShip) {
         this.parallelism = parallelism;
         this.configsToShip = configsToShip;
      }

      int getParallelism() {
         return this.parallelism;
      }

      Map getConfigsToShip() {
         return this.configsToShip;
      }
   }

   static class ManagerRunnable implements Runnable {
      private final ClusterRunner clusterRunner;
      private final PipelineConfiguration pipelineConf;
      private final PipelineConfigBean pipelineConfigBean;
      private final String runningUser;

      public ManagerRunnable(ClusterRunner clusterRunner, PipelineConfiguration pipelineConf, PipelineConfigBean pipelineConfigBean, String runningUser) {
         this.clusterRunner = clusterRunner;
         this.pipelineConf = pipelineConf;
         this.pipelineConfigBean = pipelineConfigBean;
         this.runningUser = runningUser;
      }

      public void run() {
         try {
            this.checkStatus();
         } catch (Throwable var3) {
            String msg = "Unexpected error: " + var3;
            ClusterRunner.LOG.error(msg, var3);
         }

      }

      private void checkStatus() throws PipelineStoreException, PipelineRunnerException {
         if (this.clusterRunner.getState().getStatus().isActive()) {
            PipelineState ps = this.clusterRunner.getState();
            ApplicationState appState = new ApplicationState((Map)ps.getAttributes().get("cluster.application.state"));
            this.clusterRunner.connect(this.runningUser, appState, this.pipelineConf, this.pipelineConfigBean);
         }

         if (!this.clusterRunner.getState().getStatus().isActive() || this.clusterRunner.getState().getStatus() == PipelineStatus.RETRY) {
            ClusterRunner.LOG.debug(Utils.format("Cancelling the task as the runner is in a non-active state '{}'", new Object[]{this.clusterRunner.getState()}));
            this.clusterRunner.cancelRunnable();
         }

      }
   }
}
