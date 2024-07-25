package com.streamsets.datacollector.execution.manager.standalone;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.streamsets.datacollector.execution.EventListenerManager;
import com.streamsets.datacollector.execution.Manager;
import com.streamsets.datacollector.execution.PipelineState;
import com.streamsets.datacollector.execution.PipelineStateStore;
import com.streamsets.datacollector.execution.PipelineStatus;
import com.streamsets.datacollector.execution.PreviewStatus;
import com.streamsets.datacollector.execution.Previewer;
import com.streamsets.datacollector.execution.PreviewerListener;
import com.streamsets.datacollector.execution.Runner;
import com.streamsets.datacollector.execution.StateEventListener;
import com.streamsets.datacollector.execution.StatsCollectorPreviewer;
import com.streamsets.datacollector.execution.StatsCollectorRunner;
import com.streamsets.datacollector.execution.manager.PipelineManagerException;
import com.streamsets.datacollector.execution.manager.PreviewerProvider;
import com.streamsets.datacollector.execution.manager.RunnerProvider;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.metrics.MetricsCache;
import com.streamsets.datacollector.metrics.MetricsConfigurator;
import com.streamsets.datacollector.restapi.bean.PreviewInfoJson;
import com.streamsets.datacollector.runner.Pipeline;
import com.streamsets.datacollector.runner.explorer.Explorer;
import com.streamsets.datacollector.runner.explorer.ExplorerService;
import com.streamsets.datacollector.security.GroupsInScope;
import com.streamsets.datacollector.security.kafka.KafkaKerberosUtil;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.store.PipelineInfo;
import com.streamsets.datacollector.store.PipelineStoreException;
import com.streamsets.datacollector.store.PipelineStoreTask;
import com.streamsets.datacollector.task.AbstractTask;
import com.streamsets.datacollector.usagestats.StatsCollector;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.datacollector.validation.ValidationError;
import com.streamsets.dc.execution.manager.standalone.ResourceManager;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import com.streamsets.pipeline.lib.util.ExceptionUtils;
import dagger.ObjectGraph;
import java.io.IOException;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class BasePipelineManager extends AbstractTask implements Manager, PreviewerListener {
   private static final Logger LOG = LoggerFactory.getLogger(BasePipelineManager.class);
   private static final String PIPELINE_MANAGER = "PipelineManager";
   private static final String NAME_AND_REV_SEPARATOR = "::";
   static final boolean DEFAULT_RUNNER_RESTART_PIPELINES = true;
   static final String RUNNER_RESTART_PIPELINES = "runner.boot.pipeline.restart";
   @VisibleForTesting
   static final Set<PosixFilePermission> GLOBAL_ALL_PERM = PosixFilePermissions.fromString("rwxrwxrwx");
   @VisibleForTesting
   static final Set<PosixFilePermission> USER_ONLY_PERM = PosixFilePermissions.fromString("rwx------");
   private final ObjectGraph objectGraph;
   private final KafkaKerberosUtil kafkaKerberosUtil;
   private Cache<String, RunnerInfo> runnerCache;
   private Cache<String, Previewer> previewerCache;
   private ScheduledFuture<?> previewCleanerFuture;

   public BasePipelineManager(ObjectGraph objectGraph) {
      super("PipelineManager");
      this.objectGraph = objectGraph;
      this.objectGraph.inject(this);
      this.getEventListenerManager().addStateEventListener(this.getResourceManager());
      MetricsConfigurator.registerJmxMetrics(this.getRuntimeInfo().getMetrics());
      this.kafkaKerberosUtil = new KafkaKerberosUtil(this.getConfiguration());
   }

   protected abstract RuntimeInfo getRuntimeInfo();

   protected abstract Configuration getConfiguration();

   protected abstract PipelineStoreTask getPipelineStore();

   protected abstract PipelineStateStore getPipelineStateStore();

   protected abstract StageLibraryTask getStageLibrary();

   protected abstract SafeScheduledExecutorService getManagerExecutor();

   protected abstract RunnerProvider getRunnerProvider();

   protected abstract PreviewerProvider getPreviewerProvider();

   protected abstract ResourceManager getResourceManager();

   protected abstract EventListenerManager getEventListenerManager();

   protected abstract StatsCollector getStatsCollector();

   protected abstract ExplorerService getExplorerService();

   public void addStateEventListener(StateEventListener listener) {
      this.getEventListenerManager().addStateEventListener(listener);
   }

   public Previewer createPreviewer(String user, String name, String rev, List interceptorConfs, Function afterActionsFunction, boolean remote, boolean onlySchema, Map connections) throws PipelineException {
      Previewer previewer = this.createRawPreviewer(user, name, rev, interceptorConfs, afterActionsFunction, remote, onlySchema, connections);
      previewer = new StatsCollectorPreviewer(previewer, this.getStatsCollector());
      this.previewerCache.put(previewer.getId(), previewer);
      return previewer;
   }

   private Previewer createRawPreviewer(String user, String name, String rev, List interceptorConfs, Function afterActionsFunction, boolean remote, boolean onlySchema, Map connections) throws PipelineException {
      if (!this.getPipelineStore().hasPipeline(name)) {
         throw new PipelineStoreException(ContainerError.CONTAINER_0200, new Object[]{name});
      } else {
         Previewer previewer = this.getPreviewerProvider().createPreviewer(user, name, rev, this, this.objectGraph, interceptorConfs, afterActionsFunction, remote, onlySchema, connections);
         return previewer;
      }
   }

   private Pipeline getPipeline(String user, String name, String rev) throws PipelineException {
      return this.createRawPreviewer(user, name, rev, Collections.emptyList(), (p) -> {
         return null;
      }, false, false, new HashMap()).getRawPipeline();
   }

   public Previewer getPreviewer(String previewerId) {
      Utils.checkNotNull(previewerId, "previewerId");
      Previewer previewer = (Previewer)this.previewerCache.getIfPresent(previewerId);
      if (previewer == null) {
         LOG.warn("Cannot find the previewer in cache for id: '{}'", previewerId);
      }

      return previewer;
   }

   public Runner getRunner(String name, String rev) throws PipelineException {
      if (!this.getPipelineStore().hasPipeline(name)) {
         throw new PipelineStoreException(ContainerError.CONTAINER_0200, new Object[]{name});
      } else {
         String nameAndRevString = getNameAndRevString(name, rev);

         RunnerInfo runnerInfo;
         try {
            runnerInfo = this.runnerCache.get(nameAndRevString, () -> {
               ExecutionMode executionMode = this.getPipelineStateStore().getState(name, rev).getExecutionMode();
               Runner runner = this.getRunner(name, rev, executionMode);
               return new RunnerInfo(runner, executionMode);
            });
            ExecutionMode cachedExecutionMode = runnerInfo.executionMode;
            ExecutionMode persistentExecutionMode = this.getPipelineStateStore().getState(name, rev).getExecutionMode();
            if (cachedExecutionMode == ExecutionMode.CLUSTER) {
               LOG.info("Upgrading execution mode from " + ExecutionMode.CLUSTER + " to " + persistentExecutionMode);
               runnerInfo.executionMode = persistentExecutionMode;
            }

            if (runnerInfo.executionMode != this.getPipelineStateStore().getState(name, rev).getExecutionMode()) {
               LOG.info(Utils.format("Invalidate the existing runner for pipeline '{}::{}' as execution mode has changed", new Object[]{name, rev}));
               if (!this.removeRunnerIfNotActive(runnerInfo.runner)) {
                  throw new PipelineManagerException(ValidationError.VALIDATION_0082, new Object[]{this.getPipelineStateStore().getState(name, rev).getExecutionMode(), runnerInfo.executionMode});
               }

               return this.getRunner(name, rev);
            }
         } catch (ExecutionException var7) {
            if (var7.getCause() instanceof RuntimeException) {
               throw (RuntimeException)var7.getCause();
            }

            if (var7.getCause() instanceof PipelineStoreException) {
               throw (PipelineStoreException)var7.getCause();
            }

            throw new PipelineStoreException(ContainerError.CONTAINER_0114, new Object[]{var7.toString(), var7});
         }

         return runnerInfo.runner;
      }
   }

   public List getPipelines() throws PipelineStoreException {
      List pipelineInfoList = this.getPipelineStore().getPipelines();
      List pipelineStateList = new ArrayList();
      Iterator var3 = pipelineInfoList.iterator();

      while(var3.hasNext()) {
         PipelineInfo pipelineInfo = (PipelineInfo)var3.next();
         String name = pipelineInfo.getPipelineId();
         String rev = pipelineInfo.getLastRev();

         try {
            PipelineState pipelineState = this.getPipelineStateStore().getState(name, rev);
            pipelineStateList.add(pipelineState);
         } catch (Exception var8) {
            LOG.error(Utils.format("State file not found for pipeline {}", new Object[]{name}), var8);
         }
      }

      return pipelineStateList;
   }

   public int getPipelineCount() throws PipelineException {
      return this.getPipelineStore().getPipelines().size();
   }

   public PipelineState getPipelineState(String name, String rev) throws PipelineStoreException {
      return this.getPipelineStateStore().getState(name, rev);
   }

   public PipelineState getPipelineStateFromRunHistory(String jobId, String jobRunCount) throws PipelineException {
      return this.getPipelineStateStore().getStateFromRunHistory(jobId, jobRunCount);
   }

   public boolean isPipelineActive(String name, String rev) throws PipelineException {
      if (!this.getPipelineStore().hasPipeline(name)) {
         throw new PipelineStoreException(ContainerError.CONTAINER_0200, new Object[]{name});
      } else {
         RunnerInfo runnerInfo = null;
         if (this.runnerCache != null) {
            runnerInfo = (RunnerInfo)this.runnerCache.getIfPresent(getNameAndRevString(name, rev));
         }

         return runnerInfo != null && runnerInfo.runner.getState().getStatus().isActive();
      }
   }

   public void runTask() {
      this.previewerCache = new MetricsCache(this.getRuntimeInfo().getMetrics(), "manager-previewer-cache", CacheBuilder.newBuilder().expireAfterAccess(5L, TimeUnit.MINUTES).removalListener((removal) -> {
         Previewer previewer = (Previewer)removal.getValue();
         LOG.warn("Evicting idle previewer '{}::{}'::'{}' in status '{}'", new Object[]{previewer.getName(), previewer.getRev(), previewer.getId(), previewer.getStatus()});

         try {
            previewer.stop();
         } catch (Exception var3) {
            LOG.warn("{} attempting to stop evicted previewer: {}", new Object[]{var3.getClass().getSimpleName(), var3.getMessage(), var3});
         }

      }).build());
      this.previewCleanerFuture = this.getManagerExecutor().scheduleWithFixedDelay(() -> {
         LOG.debug("Triggering previewer cache cleanup");
         this.previewerCache.cleanUp();
      }, 5L, 5L, TimeUnit.MINUTES);
      this.runnerCache = new MetricsCache(this.getRuntimeInfo().getMetrics(), "manager-runner-cache", CacheBuilder.newBuilder().build());
      RunnerEvictionListener runnerEvictionListener = new RunnerEvictionListener(this.runnerCache);
      this.getEventListenerManager().addStateEventListener(runnerEvictionListener);

      List<PipelineInfo> pipelineInfoList;
      try {
         pipelineInfoList = this.getPipelineStore().getPipelines();
      } catch (PipelineStoreException var13) {
         throw new RuntimeException("Cannot load the list of pipelines from StateStore", var13);
      }

      Iterator var3 = pipelineInfoList.iterator();

      while(var3.hasNext()) {
         PipelineInfo pipelineInfo = (PipelineInfo)var3.next();
         String name = pipelineInfo.getPipelineId();
         String rev = pipelineInfo.getLastRev();

         try {
            if (this.isRemotePipeline(name, rev) && !this.getRuntimeInfo().isDPMEnabled()) {
               LOG.info(Utils.format("Not activating remote pipeline'{}:{}' as DPM is disabled ", new Object[]{name, rev}));
            } else {
               if (this.isRemotePipeline(name, rev) && this.getStatsCollector().isMeteringActive()) {
                  try {
                     this.getStatsCollector().loadPipeline(name, rev);
                  } catch (Exception var12) {
                     LOG.error(Utils.format("Error while trying to recreate metering info for pipeline '{}::{}'. Moving pipeline to START_ERROR", new Object[]{name, rev}), var12);
                     PipelineState pipelineState = this.getPipelineStateStore().getState(name, rev);
                     this.getPipelineStateStore().saveState(pipelineState.getUser(), name, rev, PipelineStatus.START_ERROR, "Could not get metering info", pipelineState.getAttributes(), pipelineState.getExecutionMode(), pipelineState.getMetrics(), pipelineState.getRetryAttempt(), pipelineState.getNextRetryTimeStamp());
                  }
               }

               PipelineState pipelineState = this.getPipelineStateStore().getState(name, rev);
               if (pipelineState.getStatus().isActive()) {
                  ExecutionMode executionMode = pipelineState.getExecutionMode();
                  Runner runner = this.getRunner(name, rev, executionMode);
                  runner.prepareForDataCollectorStart(pipelineState.getUser(), Collections.emptyList());
                  if (runner.getState().getStatus() == PipelineStatus.DISCONNECTED) {
                     this.runnerCache.put(getNameAndRevString(name, rev), new RunnerInfo(runner, executionMode));

                     try {
                        String user = pipelineState.getUser();
                        GroupsInScope.executeIgnoreGroups(() -> {
                           runner.onDataCollectorStart(user, Collections.emptyList());
                           return null;
                        });
                     } catch (Exception var11) {
                        ExceptionUtils.throwUndeclared(var11.getCause());
                     }
                  }
               }
            }
         } catch (Exception var14) {
            LOG.error(Utils.format("Error while processing pipeline '{}::{}'", new Object[]{name, rev}), var14);
         }
      }

   }

   @VisibleForTesting
   boolean isRunnerPresent(String name, String rev) {
      return this.runnerCache.getIfPresent(getNameAndRevString(name, rev)) != null;
   }

   private boolean removeRunnerIfNotActive(Runner runner) throws PipelineStoreException {
      if (!runner.getState().getStatus().isActive()) {
         this.runnerCache.invalidate(getNameAndRevString(runner.getName(), runner.getRev()));
         runner.close();
         LOG.info("Removing runner for pipeline '{}::'{}'", runner.getName(), runner.getRev());
         return true;
      } else {
         return false;
      }
   }

   protected void initTask() {
      this.getRuntimeInfo();
      if ("sdc".equals(this.getRuntimeInfo().getProductName())) {
         LOG.debug("Initializing task for Data Collector; attempting to clean any existing Kafka temp keytab directory");
         this.cleanUpKafkaKeytabDir();
      }

   }

   private void cleanUpKafkaKeytabDir() {
      try {
         this.kafkaKerberosUtil.cleanUpKeytabDirectory();
      } catch (IOException var2) {
         LOG.error("IOException attempting to clean up temp keytab directory", var2);
      }

   }

   public void stopTask() {
      if (this.runnerCache != null) {
         Iterator var1 = this.runnerCache.asMap().values().iterator();

         while(var1.hasNext()) {
            RunnerInfo runnerInfo = (RunnerInfo)var1.next();
            Runner runner = runnerInfo.runner;

            try {
               runner.close();
               PipelineState pipelineState = this.getPipelineStateStore().getState(runner.getName(), runner.getRev());
               runner.onDataCollectorStop(pipelineState.getUser());
            } catch (Exception var6) {
               LOG.warn("Failed to stop the runner for pipeline: {} and rev: {} due to: {}", new Object[]{runner.getName(), runner.getRev(), var6.toString(), var6});
            }
         }

         this.runnerCache.invalidateAll();
         var1 = this.previewerCache.asMap().values().iterator();

         while(var1.hasNext()) {
            Previewer previewer = (Previewer)var1.next();

            try {
               previewer.stop();
            } catch (Exception var5) {
               LOG.warn("Failed to stop the previewer: {}::{}::{} due to: {}", new Object[]{previewer.getName(), previewer.getRev(), previewer.getId(), var5.toString(), var5});
            }
         }
      }

      if (this.previewerCache != null) {
         this.previewerCache.invalidateAll();
      }

      if (this.previewCleanerFuture != null) {
         this.previewCleanerFuture.cancel(true);
      }

      if (this.getManagerExecutor() != null) {
         this.getManagerExecutor().shutdown();
      }

      this.getRuntimeInfo();
      if ("sdc".equals(this.getRuntimeInfo().getProductName())) {
         this.cleanUpKafkaKeytabDir();
      }

      LOG.info("Stopped Production Pipeline Manager");
   }

   public void statusChange(String id, PreviewStatus status) {
      LOG.debug("Status of previewer with id: '{}' changed to status: '{}'", id, status);
      this.getStatsCollector().previewStatusChanged(status, id, this.getPreviewer(id));
   }

   public void outputRetrieved(String id) {
      LOG.debug("Removing previewer with id:  '{}' from cache as output is retrieved", id);
      this.previewerCache.invalidate(id);
   }

   public boolean isRemotePipeline(String name, String rev) throws PipelineStoreException {
      Object isRemote = this.getPipelineStateStore().getState(name, rev).getAttributes().get("IS_REMOTE_PIPELINE");
      return isRemote == null ? false : (Boolean)isRemote;
   }

   private Runner getRunner(String name, String rev, ExecutionMode executionMode) throws PipelineStoreException {
      if (executionMode == null) {
         executionMode = ExecutionMode.STANDALONE;
      }

      Runner runner = this.getRunnerProvider().createRunner(name, rev, this.objectGraph, executionMode);
      return new StatsCollectorRunner(runner, this.getStatsCollector());
   }

   static String getNameAndRevString(String name, String rev) {
      return name + "::" + rev;
   }

   public Explorer getExplorer(String user, String pipelineId, String rev, String stageId) throws PipelineException {
      Pipeline pipeline = this.getPipeline(user, pipelineId, rev);
      return this.getExplorerService().getExplorer(user, this.getExplorerService().convertToExplorerPipeline(pipeline), stageId);
   }

   public Explorer getExplorer(String explorerId) throws PipelineException {
      return this.getExplorerService().getExplorer(explorerId);
   }

   static class RunnerInfo {
      private final Runner runner;
      private ExecutionMode executionMode;

      RunnerInfo(Runner runner, ExecutionMode executionMode) {
         this.runner = runner;
         this.executionMode = executionMode;
      }

      public Runner getRunner() {
         return this.runner;
      }
   }
}
