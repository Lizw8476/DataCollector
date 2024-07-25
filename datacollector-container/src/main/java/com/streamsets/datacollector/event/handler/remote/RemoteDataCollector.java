package com.streamsets.datacollector.event.handler.remote;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.blobstore.BlobStoreTask;
import com.streamsets.datacollector.callback.CallbackInfo;
import com.streamsets.datacollector.callback.CallbackObjectType;
import com.streamsets.datacollector.cluster.BaseClusterProvider;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.RuleDefinitions;
import com.streamsets.datacollector.config.dto.ValidationStatus;
import com.streamsets.datacollector.creation.PipelineBeanCreator;
import com.streamsets.datacollector.creation.PipelineConfigBean;
import com.streamsets.datacollector.event.client.api.EventClient;
import com.streamsets.datacollector.event.client.impl.EventClientImpl;
import com.streamsets.datacollector.event.dto.AckEvent;
import com.streamsets.datacollector.event.dto.AckEventStatus;
import com.streamsets.datacollector.event.dto.EventType;
import com.streamsets.datacollector.event.dto.PipelineStartEvent;
import com.streamsets.datacollector.event.dto.WorkerInfo;
import com.streamsets.datacollector.event.handler.DataCollector;
import com.streamsets.datacollector.execution.Manager;
import com.streamsets.datacollector.execution.PipelineState;
import com.streamsets.datacollector.execution.PipelineStateStore;
import com.streamsets.datacollector.execution.PipelineStatus;
import com.streamsets.datacollector.execution.PreviewOutput;
import com.streamsets.datacollector.execution.PreviewStatus;
import com.streamsets.datacollector.execution.Previewer;
import com.streamsets.datacollector.execution.Runner;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.masking.PIIMasker;
import com.streamsets.datacollector.restapi.bean.SourceOffsetJson;
import com.streamsets.datacollector.runner.production.OffsetFileUtil;
import com.streamsets.datacollector.runner.production.SourceOffset;
import com.streamsets.datacollector.security.GroupsInScope;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.store.AclStoreTask;
import com.streamsets.datacollector.store.PipelineInfo;
import com.streamsets.datacollector.store.PipelineStoreException;
import com.streamsets.datacollector.store.PipelineStoreTask;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.datacollector.util.LogUtil;
import com.streamsets.datacollector.util.PipelineDirectoryUtil;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.datacollector.validation.Issues;
import com.streamsets.datacollector.validation.PipelineConfigurationValidator;
import com.streamsets.lib.security.acl.dto.Acl;
import com.streamsets.lib.security.http.DpmClientInfo;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import com.streamsets.pipeline.lib.util.ExceptionUtils;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Future;
import java.util.function.Function;
import java.util.stream.Stream;
import javax.inject.Inject;
import javax.inject.Named;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

public class RemoteDataCollector implements DataCollector {
   public static final String IS_REMOTE_PIPELINE = "IS_REMOTE_PIPELINE";
   public static final String SCH_GENERATED_PIPELINE_NAME = "SCH_GENERATED_PIPELINE_NAME";
   public static final String ENABLE_SNOWPARK_DEBUGGING = "ENABLE_SNOWPARK_DEBUGGING";
   private static final String NAME_AND_REV_SEPARATOR = "::";
   private static final String JOB_ID = "JOB_ID";
   private static final String JOB_RUN_COUNT = "JOB_RUN_COUNT";
   private static final Logger LOG = LoggerFactory.getLogger(RemoteDataCollector.class);
   public static final String JOB_METRICS_URL = "jobrunner/rest/v1/jobs/metrics";
   public static final String MESSAGING_EVENTS_URL = "messaging/rest/v1/events";
   public static final String SNAPSHOT_LABEL = "Snapshot1";
   public static final String DRIVER_ALL_LOG_FILE = "driver-all.log";
   private final Configuration configuration;
   protected final Manager manager;
   private final PipelineStoreTask pipelineStore;
   private final List<String> validatorIdList;
   private final PipelineStateStore pipelineStateStore;
   private final RemoteStateEventListener stateEventListener;
   private final AclStoreTask aclStoreTask;
   private final AclCacheHelper aclCacheHelper;
   private final RuntimeInfo runtimeInfo;
   private final BuildInfo buildInfo;
   private final StageLibraryTask stageLibrary;
   private final BlobStoreTask blobStoreTask;
   private final SafeScheduledExecutorService eventHandlerExecutor;
   private final EventClient eventClient;
   private String jobRunnerMetricsUrl;
   private final Map<String, String> requestHeader;
   protected static final String SEND_METRIC_ATTEMPTS = "pipeline.metrics.attempts";
   protected static final int DEFAULT_SEND_METRIC_ATTEMPTS = 0;
   static final String RUN_HISTORY_ENABLED_CONFIG = "dpm.runHistory.enabled";
   static final boolean RUN_HISTORY_ENABLED_CONFIG_DEFAULT = true;

   @Inject
   public RemoteDataCollector(Configuration configuration, Manager manager, PipelineStoreTask pipelineStore, PipelineStateStore pipelineStateStore, AclStoreTask aclStoreTask, RemoteStateEventListener stateEventListener, RuntimeInfo runtimeInfo, BuildInfo buildInfo, AclCacheHelper aclCacheHelper, StageLibraryTask stageLibrary, BlobStoreTask blobStoreTask, @Named("eventHandlerExecutor") SafeScheduledExecutorService eventHandlerExecutor) {
      this.configuration = configuration;
      this.manager = manager;
      this.pipelineStore = pipelineStore;
      this.pipelineStateStore = pipelineStateStore;
      this.validatorIdList = new ArrayList();
      this.stateEventListener = stateEventListener;
      this.runtimeInfo = runtimeInfo;
      this.buildInfo = buildInfo;
      this.aclStoreTask = aclStoreTask;
      this.aclCacheHelper = aclCacheHelper;
      this.stageLibrary = stageLibrary;
      this.blobStoreTask = blobStoreTask;
      this.eventHandlerExecutor = eventHandlerExecutor;
      PipelineBeanCreator.prepareForConnections(configuration, runtimeInfo);
      this.requestHeader = new HashMap();
      this.requestHeader.put("X-Requested-By", "SDC");
      this.jobRunnerMetricsUrl = "jobrunner/rest/v1/jobs/metrics";
      this.eventClient = new EventClientImpl(configuration, () -> {
         return (DpmClientInfo)runtimeInfo.getAttribute(DpmClientInfo.RUNTIME_INFO_ATTRIBUTE_KEY);
      });
   }

   PipelineStoreTask getPipelineStoreTask() {
      return this.pipelineStore;
   }

   public void init() {
      this.stateEventListener.init();
      this.manager.addStateEventListener(this.stateEventListener);
   }

   public void start(Runner.StartPipelineContext context, PipelineStartEvent pipelineStartEvent) throws PipelineException, StageException {
      String name = pipelineStartEvent.getName();
      String rev = pipelineStartEvent.getRev();
      Set groups = null;
      if (pipelineStartEvent.getGroups() != null) {
         groups = new HashSet(pipelineStartEvent.getGroups());
      }

      try {
         Callable callable = () -> {
            PipelineState pipelineState = this.pipelineStateStore.getState(name, rev);
            pipelineState.getAttributes().put("ENABLE_SNOWPARK_DEBUGGING", pipelineStartEvent.isEnableSnowparkDebugging());
            this.pipelineStateStore.saveState(context.getUser(), name, rev, pipelineState.getStatus(), pipelineState.getMessage(), pipelineState.getAttributes(), pipelineState.getExecutionMode(), pipelineState.getMetrics(), pipelineState.getRetryAttempt(), pipelineState.getNextRetryTimeStamp());
            if (pipelineState.getStatus().isActive()) {
               LOG.warn("Pipeline {}:{} is already in active state {}", new Object[]{pipelineState.getPipelineId(), pipelineState.getRev(), pipelineState.getStatus()});
            } else {
               MDC.put("s-user", PIIMasker.maskIfNeededByHash(context.getUser()));
               PipelineInfo pipelineInfo = this.pipelineStore.getInfo(name);
               LogUtil.injectPipelineInMDC(pipelineInfo.getTitle(), name);
               if (pipelineStartEvent.isStartAndCaptureSnapshot()) {
                  this.manager.getRunner(name, rev).startAndCaptureSnapshot(context, pipelineStartEvent.getRunId(), "Snapshot1", 1, 10);
               } else {
                  this.manager.getRunner(name, rev).start(context);
               }
            }

            return null;
         };
         if (groups != null) {
            GroupsInScope.execute(groups, callable);
         } else {
            GroupsInScope.executeIgnoreGroups(callable);
         }
      } catch (Exception var10) {
         LOG.warn(Utils.format("Error while starting pipeline: {} is {}", new Object[]{name, var10}), var10);
         if (var10.getCause() != null) {
            ExceptionUtils.throwUndeclared(var10.getCause());
         } else {
            ExceptionUtils.throwUndeclared(var10);
         }
      } finally {
         MDC.clear();
      }

   }

   public void stop(String user, String name, String rev) throws PipelineException {
      this.manager.getRunner(name, rev).stop(user);
   }

   public void delete(String name, String rev) throws PipelineException {
      if (this.configuration.get("dpm.runHistory.enabled", true)) {
         try {
            PipelineConfigBean pipelineConfigBean = PipelineBeanCreator.get().create(this.pipelineStore.load(name, rev), new ArrayList(), null, null, null);
            this.delete(pipelineConfigBean, name, rev);
         } catch (Exception var4) {
            LOG.error("Failed to move files from runInfo to runHistory: {}", var4.getMessage(), var4);
         }
      }

      this.pipelineStore.delete(name);
      this.pipelineStore.deleteRules(name);
   }

   @VisibleForTesting
   void delete(PipelineConfigBean pipelineConfigBean, String name, String rev) throws Exception {
      if (pipelineConfigBean.constants != null && pipelineConfigBean.constants.containsKey("JOB_ID") && pipelineConfigBean.constants.containsKey("JOB_RUN_COUNT")) {
         String jobId = (String)pipelineConfigBean.constants.get("JOB_ID");
         String jobRunCount = (String)pipelineConfigBean.constants.get("JOB_RUN_COUNT");
         File pipelineDir = PipelineDirectoryUtil.getPipelineDir(this.runtimeInfo, name, rev);
         File runTimeHistoryDir = PipelineDirectoryUtil.getPipelineRunHistoryDir(this.runtimeInfo, jobId, jobRunCount);
         BaseClusterProvider.doCopyDirectory(pipelineDir, runTimeHistoryDir);
         Stream<Path> walkStream = Files.walk(Paths.get(pipelineDir.getParent()));

         try {
            walkStream.filter((p) -> {
               return p.toFile().isFile();
            }).forEach((f) -> {
               if (f.toString().endsWith("driver-all.log")) {
                  try {
                     InputStream in = Files.newInputStream(f.toAbsolutePath());

                     try {
                        OutputStream out = Files.newOutputStream((new File(runTimeHistoryDir, "driver-all.log")).toPath());

                        try {
                           IOUtils.copy(in, out);
                        } catch (Throwable var8) {
                           if (out != null) {
                              try {
                                 out.close();
                              } catch (Throwable var7) {
                                 var8.addSuppressed(var7);
                              }
                           }

                           throw var8;
                        }

                        if (out != null) {
                           out.close();
                        }
                     } catch (Throwable var9) {
                        if (in != null) {
                           try {
                              in.close();
                           } catch (Throwable var6) {
                              var9.addSuppressed(var6);
                           }
                        }

                        throw var9;
                     }

                     if (in != null) {
                        in.close();
                     }
                  } catch (IOException var10) {
                     throw new RuntimeException(var10);
                  }
               }

            });
         } catch (Throwable var12) {
            if (walkStream != null) {
               try {
                  walkStream.close();
               } catch (Throwable var11) {
                  var12.addSuppressed(var11);
               }
            }

            throw var12;
         }

         if (walkStream != null) {
            walkStream.close();
         }
      }

   }

   public void deleteHistory(String user, String name, String rev) throws PipelineException {
      this.manager.getRunner(name, rev).deleteHistory();
   }

   @VisibleForTesting
   boolean pipelineStateExists(String name, String rev) throws PipelineException {
      try {
         this.pipelineStateStore.getState(name, rev);
         return true;
      } catch (PipelineStoreException var4) {
         if (var4.getErrorCode().getCode().equals(ContainerError.CONTAINER_0209.name())) {
            return false;
         } else {
            throw var4;
         }
      }
   }

   public String savePipeline(String user, String name, String rev, String description, SourceOffset offset, PipelineConfiguration pipelineConfiguration, RuleDefinitions ruleDefinitions, Acl acl, Map metadata, Map connections) {
      UUID uuid = null;

      try {
         uuid = (UUID)GroupsInScope.executeIgnoreGroups(() -> {
            if (!this.pipelineStore.hasPipeline(name) && this.pipelineStateExists(name, rev)) {
               LOG.warn("Deleting state file for pipeline {} as pipeline is deleted", name);
               this.pipelineStateStore.delete(name, rev);
            }

            UUID uuidRet = this.pipelineStore.create(user, name, name, description, true, false, metadata).getUuid();
            pipelineConfiguration.setUuid(uuidRet);
            pipelineConfiguration.setPipelineId(name);
            PipelineConfigurationValidator validator = (new PipelineConfigurationValidator.Builder()).setStageLibraryTask(this.stageLibrary).setBuildInfo(this.buildInfo).setName(name).setPipelineConfiguration(pipelineConfiguration).setUser(user).setConnections(connections).build();
            PipelineConfiguration validatedPipelineConfig = validator.validate();
            this.pipelineStore.save(user, name, rev, description, validatedPipelineConfig, true);
            this.pipelineStore.storeRules(name, rev, ruleDefinitions, false);
            if (acl != null) {
               this.aclStoreTask.saveAcl(name, acl);
            }

            LOG.info("Offset for remote pipeline '{}:{}' is {}", new Object[]{name, rev, offset});
            if (offset != null) {
               OffsetFileUtil.saveSourceOffset(this.runtimeInfo, name, rev, offset);
            }

            return uuidRet;
         });
      } catch (Exception var16) {
         LOG.warn(Utils.format("Error while saving pipeline: {} is {}", new Object[]{name, var16}), var16);
         if (var16.getCause() != null) {
            ExceptionUtils.throwUndeclared(var16.getCause());
         } else {
            ExceptionUtils.throwUndeclared(var16);
         }
      } finally {
         MDC.clear();
      }

      return uuid.toString();
   }

   public void savePipelineRules(String name, String rev, RuleDefinitions ruleDefinitions) throws PipelineException {
      this.pipelineStore.getInfo(name);
      ruleDefinitions.setUuid(this.pipelineStore.retrieveRules(name, rev).getUuid());
      this.pipelineStore.storeRules(name, rev, ruleDefinitions, false);
   }

   public void resetOffset(String user, String name, String rev) throws PipelineException {
      this.manager.getRunner(name, rev).resetOffset(user);
   }

   public void validateConfigs(String user, String name, String rev, List interceptorConfs) throws PipelineException {
      Previewer previewer = this.manager.createPreviewer(user, name, rev, interceptorConfs, (p) -> {
         return null;
      }, false, false, new HashMap());
      previewer.validateConfigs(1000L);
      this.validatorIdList.add(previewer.getId());
   }

   public String previewConnection(String user, String name, String rev, long timeoutMillis, List interceptorConfs, Function afterActionsFunction, Map connections) {
      String previewerId = null;

      try {
         previewerId = (String)GroupsInScope.executeIgnoreGroups(() -> {
            Previewer previewer = this.manager.createPreviewer(user, name, rev, interceptorConfs, afterActionsFunction, false, false, connections);
            previewer.validateConfigs(timeoutMillis);
            return previewer.getId();
         });
      } catch (Exception var14) {
         LOG.warn(Utils.format("Error while previewing connection: {} is {}", new Object[]{name, var14}), var14);
         if (var14.getCause() != null) {
            ExceptionUtils.throwUndeclared(var14.getCause());
         } else {
            ExceptionUtils.throwUndeclared(var14);
         }
      } finally {
         MDC.clear();
      }

      return previewerId;
   }

   public String previewPipeline(String user, String name, String rev, int batches, int batchSize, boolean skipTargets, boolean skipLifecycleEvents, String stopStage, List stagesOverride, long timeoutMillis, boolean testOrigin, List interceptorConfs, Function afterActionsFunction, Map connections) {
      String previewerId = null;

      try {
         previewerId = (String)GroupsInScope.executeIgnoreGroups(() -> {
            Previewer previewer = this.manager.createPreviewer(user, name, rev, interceptorConfs, afterActionsFunction, false, false, connections);
            previewer.validateConfigs(timeoutMillis);

            try {
               previewer.waitForCompletion(timeoutMillis);
            } catch (PipelineException var18) {
            }

            if (previewer.getStatus() == PreviewStatus.VALID) {
               previewer.start(batches, batchSize, skipTargets, skipLifecycleEvents, stopStage, stagesOverride, timeoutMillis, testOrigin);
            }

            return previewer.getId();
         });
      } catch (Exception var21) {
         LOG.warn(Utils.format("Error while previewing pipeline: {} is {}", new Object[]{name, var21}), var21);
         if (var21.getCause() != null) {
            ExceptionUtils.throwUndeclared(var21.getCause());
         } else {
            ExceptionUtils.throwUndeclared(var21);
         }
      } finally {
         MDC.clear();
      }

      return previewerId;
   }

   public Future stopAndDelete(String user, String name, String rev, long forceTimeoutMillis) {
      LOG.info("Pipeline will be stopped and deleted, force timeout is {}", forceTimeoutMillis);
      Future ackEventFuture = this.eventHandlerExecutor.submit(new StopAndDeleteCallable(this, user, name, rev, forceTimeoutMillis, this.eventClient, this.jobRunnerMetricsUrl, this.requestHeader, this.configuration));
      return ackEventFuture;
   }

   @VisibleForTesting
   static boolean isClusterMode(ExecutionMode executionMode) {
      return executionMode == ExecutionMode.CLUSTER || executionMode == ExecutionMode.CLUSTER_BATCH || executionMode == ExecutionMode.CLUSTER_YARN_STREAMING || executionMode == ExecutionMode.EMR_BATCH;
   }

   public List getRemotePipelinesWithChanges() throws PipelineException {
      List pipelineAndValidationStatuses = new ArrayList();

      PipelineState pipelineState;
      Map offset;
      String name;
      String rev;
      boolean isClusterMode;
      Object workerInfos;
      String title;
      int runnerCount;
      for(Iterator var2 = this.stateEventListener.getPipelineStateEvents().iterator(); var2.hasNext(); pipelineAndValidationStatuses.add(new PipelineAndValidationStatus(this.getSchGeneratedPipelineName(pipelineState), title, rev, pipelineState.getTimeStamp(), true, pipelineState.getStatus(), pipelineState.getMessage(), (Collection)workerInfos, isClusterMode, this.getSourceOffset(name, offset), null, runnerCount))) {
         Pair pipelineStateAndOffset = (Pair)var2.next();
         pipelineState = (PipelineState)pipelineStateAndOffset.getLeft();
         offset = (Map)pipelineStateAndOffset.getRight();
         name = pipelineState.getPipelineId();
         rev = pipelineState.getRev();
         isClusterMode = isClusterMode(pipelineState.getExecutionMode());
         workerInfos = new ArrayList();
         runnerCount = 0;
         if (this.pipelineStore.hasPipeline(name)) {
            title = this.pipelineStore.getInfo(name).getTitle();
            Runner runner = this.manager.getRunner(name, rev);
            if (isClusterMode) {
               workerInfos = this.getWorkers(runner.getSlaveCallbackList(CallbackObjectType.METRICS));
            }

            runnerCount = runner.getRunnerCount();
         } else {
            title = null;
         }
      }

      return pipelineAndValidationStatuses;
   }

   public List getUpdateRuntimeInfoEvents() throws PipelineException {
      return new ArrayList();
   }

   public void syncAcl(Acl acl) throws PipelineException {
      if (acl != null) {
         if (this.pipelineStore.hasPipeline(acl.getResourceId())) {
            this.aclStoreTask.saveAcl(acl.getResourceId(), acl);
         } else {
            LOG.warn(ContainerError.CONTAINER_0200.getMessage(), acl.getResourceId());
         }

      }
   }

   public void blobStore(String namespace, String id, long version, String content) throws StageException {
      this.blobStoreTask.store(namespace, id, version, content);
   }

   public void blobDelete(String namespace, String id) throws StageException {
      LOG.debug("Deleting all blob objects for namespace={} and id={}", namespace, id);
      this.blobStoreTask.deleteAllVersions(namespace, id);
   }

   public void blobDelete(String namespace, String id, long version) throws StageException {
      this.blobStoreTask.delete(namespace, id, version);
   }

   public void storeConfiguration(Map newConfiguration) throws IOException {
      RuntimeInfo.storeControlHubConfigs(this.runtimeInfo, newConfiguration);
      this.configuration.set(newConfiguration);
   }

   private List getWorkers(Collection callbackInfos) {
      List workerInfos = new ArrayList();
      Iterator var3 = callbackInfos.iterator();

      while(var3.hasNext()) {
         CallbackInfo callbackInfo = (CallbackInfo)var3.next();
         WorkerInfo workerInfo = new WorkerInfo();
         workerInfo.setWorkerURL(callbackInfo.getSdcURL());
         workerInfo.setWorkerId(callbackInfo.getSlaveSdcId());
         workerInfos.add(workerInfo);
      }

      return workerInfos;
   }

   private String getOffset(String pipelineName, String rev) {
      return OffsetFileUtil.getSourceOffset(this.runtimeInfo, pipelineName, rev);
   }

   String getSchGeneratedPipelineName(String name, String rev) throws PipelineException {
      return this.getSchGeneratedPipelineName(this.pipelineStateStore.getState(name, rev));
   }

   public String getSchGeneratedPipelineName(PipelineState pipelineState) {
      Object schGenName = pipelineState.getAttributes().get("SCH_GENERATED_PIPELINE_NAME");
      return schGenName == null ? pipelineState.getPipelineId() : (String)schGenName;
   }

   public Collection getPipelines() throws IOException, PipelineException {
      List pipelineStates = this.manager.getPipelines();
      Map pipelineStatusMap = new HashMap();
      Set localPipelineIds = new HashSet();
      Iterator var4 = pipelineStates.iterator();

      while(true) {
         PipelineState pipelineState;
         boolean isRemote;
         String name;
         String title;
         String rev;
         do {
            if (!var4.hasNext()) {
               this.aclCacheHelper.removeIfAbsent(localPipelineIds);
               this.setValidationStatus(pipelineStatusMap);
               return pipelineStatusMap.values();
            }

            pipelineState = (PipelineState)var4.next();
            isRemote = false;
            name = pipelineState.getPipelineId();
            PipelineInfo pipelineInfo = this.pipelineStore.getInfo(name);
            title = pipelineInfo.getTitle();
            rev = pipelineState.getRev();
            if (this.manager.isRemotePipeline(name, rev)) {
               isRemote = true;
            }
         } while(!isRemote && !this.manager.isPipelineActive(name, rev));

         List workerInfos = new ArrayList();
         boolean isClusterMode = isClusterMode(pipelineState.getExecutionMode());
         Runner runner = this.manager.getRunner(name, rev);
         if (isClusterMode) {
            Iterator var14 = runner.getSlaveCallbackList(CallbackObjectType.METRICS).iterator();

            while(var14.hasNext()) {
               CallbackInfo callbackInfo = (CallbackInfo)var14.next();
               WorkerInfo workerInfo = new WorkerInfo();
               workerInfo.setWorkerURL(callbackInfo.getSdcURL());
               workerInfo.setWorkerId(callbackInfo.getSlaveSdcId());
               workerInfos.add(workerInfo);
            }
         }

         Acl acl = null;
         if (!isRemote) {
            localPipelineIds.add(name);
            acl = this.aclCacheHelper.getAcl(name);
         }

         pipelineStatusMap.put(this.getNameAndRevString(name, rev), new PipelineAndValidationStatus(this.getSchGeneratedPipelineName(name, rev), title, rev, pipelineState.getTimeStamp(), isRemote, pipelineState.getStatus(), pipelineState.getMessage(), workerInfos, isClusterMode, isRemote ? this.getOffset(name, rev) : null, acl, runner.getRunnerCount()));
      }
   }

   public int getPipelineCount() throws PipelineException {
      return this.manager.getPipelineCount();
   }

   public List getRemotePipelines() throws PipelineException {
      List pipelineStates = this.manager.getPipelines();
      List remoteStates = new ArrayList();
      Iterator var3 = pipelineStates.iterator();

      while(var3.hasNext()) {
         PipelineState pipelineState = (PipelineState)var3.next();
         if (this.manager.isRemotePipeline(pipelineState.getPipelineId(), pipelineState.getRev())) {
            remoteStates.add(pipelineState);
         }
      }

      return remoteStates;
   }

   private void setValidationStatus(Map pipelineStatusMap) {
      List idsToRemove = new ArrayList();
      Iterator var3 = this.validatorIdList.iterator();

      String previewerId;
      while(var3.hasNext()) {
         previewerId = (String)var3.next();
         Previewer previewer = this.manager.getPreviewer(previewerId);
         if (previewer != null) {
            ValidationStatus validationStatus = null;
            Issues issues = null;
            String message = null;
            if (previewer != null) {
               PreviewStatus previewStatus = previewer.getStatus();
               switch (previewStatus) {
                  case INVALID:
                     validationStatus = ValidationStatus.INVALID;
                     break;
                  case TIMING_OUT:
                  case TIMED_OUT:
                     validationStatus = ValidationStatus.TIMED_OUT;
                     break;
                  case VALID:
                     validationStatus = ValidationStatus.VALID;
                     break;
                  case VALIDATING:
                     validationStatus = ValidationStatus.VALIDATING;
                     break;
                  case VALIDATION_ERROR:
                     validationStatus = ValidationStatus.VALIDATION_ERROR;
                     break;
                  default:
                     LOG.warn(Utils.format("Unrecognized validation state: '{}'", new Object[]{previewStatus}));
               }

               if (!previewStatus.isActive()) {
                  PreviewOutput previewOutput = previewer.getOutput();
                  issues = previewOutput.getIssues();
                  message = previewOutput.getMessage();
                  idsToRemove.add(previewerId);
               }
            } else {
               LOG.warn(Utils.format("Previewer is null for id: '{}'", new Object[]{previewerId}));
            }

            PipelineAndValidationStatus pipelineAndValidationStatus = (PipelineAndValidationStatus)pipelineStatusMap.get(this.getNameAndRevString(previewer.getName(), previewer.getRev()));
            if (pipelineAndValidationStatus == null) {
               LOG.warn("Preview pipeline: '{}'::'{}' doesn't exist", previewer.getName(), previewer.getRev());
            } else {
               pipelineAndValidationStatus.setValidationStatus(validationStatus);
               pipelineAndValidationStatus.setIssues(issues);
               pipelineAndValidationStatus.setMessage(message);
            }
         }
      }

      var3 = idsToRemove.iterator();

      while(var3.hasNext()) {
         previewerId = (String)var3.next();
         this.validatorIdList.remove(previewerId);
      }

   }

   private String getNameAndRevString(String name, String rev) {
      return name + "::" + rev;
   }

   @VisibleForTesting
   List getValidatorList() {
      return this.validatorIdList;
   }

   private String getSourceOffset(String pipelineId, Map offset) {
      SourceOffset sourceOffset = new SourceOffset(2, offset);

      try {
         return ObjectMapperFactory.get().writeValueAsString(new SourceOffsetJson(sourceOffset));
      } catch (JsonProcessingException var5) {
         throw new IllegalStateException(Utils.format("Failed to fetch source offset for pipeline: {} due to error: {}", new Object[]{pipelineId, var5.toString()}), var5);
      }
   }

   public Runner getRunner(String name, String rev) throws PipelineException {
      return this.manager.getRunner(name, rev);
   }

   static class StopAndDeleteCallable implements Callable {
      private final RemoteDataCollector remoteDataCollector;
      private final String pipelineName;
      private final String rev;
      private final String user;
      private final long forceStopMillis;
      private final int attempts;
      private final EventClient eventClient;
      private String jobRunnerUrl;
      private final Map requestHeader;

      public StopAndDeleteCallable(RemoteDataCollector remoteDataCollector, String user, String pipelineName, String rev, long forceStopMillis, EventClient eventClient, String jobRunnerUrl, Map requestHeader, Configuration configuration) {
         this.remoteDataCollector = remoteDataCollector;
         this.pipelineName = pipelineName;
         this.rev = rev;
         this.user = user;
         this.forceStopMillis = forceStopMillis;
         this.requestHeader = requestHeader;
         this.jobRunnerUrl = jobRunnerUrl;
         this.eventClient = eventClient;
         this.attempts = configuration.get("pipeline.metrics.attempts", 0);
      }

      private boolean waitForInactiveState(PipelineStateStore pipelineStateStore, long time) throws PipelineStoreException {
         long now = System.currentTimeMillis();

         for(PipelineState pipelineState = pipelineStateStore.getState(this.pipelineName, this.rev); pipelineState.getStatus().isActive() && System.currentTimeMillis() - now < time; pipelineState = pipelineStateStore.getState(this.pipelineName, this.rev)) {
            try {
               Thread.sleep(1000L);
            } catch (InterruptedException var8) {
               throw new IllegalStateException("Interrupted while waiting for pipeline to stop " + var8, var8);
            }
         }

         return pipelineStateStore.getState(this.pipelineName, this.rev).getStatus().isActive();
      }

      public AckEvent call() {
         long startTime = System.currentTimeMillis();
         AckEventStatus ackStatus = AckEventStatus.SUCCESS;
         String ackEventMessage = null;

         try {
            if (!this.remoteDataCollector.pipelineStore.hasPipeline(this.pipelineName)) {
               RemoteDataCollector.LOG.warn("Pipeline {}:{} is already deleted", this.pipelineName, this.rev);
               return new AckEvent(ackStatus, ackEventMessage);
            }

            PipelineStateStore pipelineStateStore = this.remoteDataCollector.pipelineStateStore;
            Manager manager = this.remoteDataCollector.manager;
            PipelineState pipelineState = pipelineStateStore.getState(this.pipelineName, this.rev);
            boolean pipelineWasAlreadyStopping = pipelineState.getStatus().equals(PipelineStatus.STOPPING);
            if (pipelineState.getStatus().isActive() && !pipelineWasAlreadyStopping) {
               try {
                  manager.getRunner(this.pipelineName, this.rev).stop(this.user);
               } catch (Exception var13) {
                  RemoteDataCollector.LOG.warn("Error while stopping the pipeline {}", var13, var13);
               }
            }

            boolean isActive = this.waitForInactiveState(pipelineStateStore, this.forceStopMillis);
            if (isActive) {
               try {
                  manager.getRunner(this.pipelineName, this.rev).forceQuit(this.user);
               } catch (Exception var12) {
                  RemoteDataCollector.LOG.warn("Cannot issue force quit on pipeline {}", this.pipelineName);
               }
            }

            isActive = this.waitForInactiveState(pipelineStateStore, 10000L);
            if (isActive) {
               pipelineStateStore.saveState(this.user, this.pipelineName, this.rev, PipelineStatus.STOPPED, "Stopping pipeline forcefully as we are performing a delete afterwards", pipelineState.getAttributes(), pipelineState.getExecutionMode(), pipelineState.getMetrics(), pipelineState.getRetryAttempt(), pipelineState.getNextRetryTimeStamp());
            }

            if (!pipelineWasAlreadyStopping) {
               try {
                  RemoteEventHandlerTask.sendPipelineMetrics(this.remoteDataCollector, this.eventClient, this.jobRunnerUrl, this.requestHeader, (long)this.attempts);
               } catch (PipelineException | IOException var11) {
                  RemoteDataCollector.LOG.error(Utils.format("Cannot send metrics for pipeline: {} due to: {}", new Object[]{pipelineState.getPipelineId(), var11}), var11);
               }
            }

            try {
               this.remoteDataCollector.delete(this.pipelineName, this.rev);
            } catch (PipelineException var14) {
               if (!ContainerError.CONTAINER_0200.getCode().equals(var14.getErrorCode().getCode())) {
                  throw var14;
               }
            }
         } catch (Exception var15) {
            ackStatus = AckEventStatus.ERROR;
            ackEventMessage = Utils.format("Remote event type {} encountered error {}", new Object[]{EventType.STOP_DELETE_PIPELINE, var15});
            RemoteDataCollector.LOG.error(var15.getMessage(), var15);
         }

         long endTime = System.currentTimeMillis();
         RemoteDataCollector.LOG.info("Time in secs to stop and delete pipeline {} is {}", this.pipelineName, (endTime - startTime) / 1000L);
         AckEvent ackEvent = new AckEvent(ackStatus, ackEventMessage);
         return ackEvent;
      }
   }
}
