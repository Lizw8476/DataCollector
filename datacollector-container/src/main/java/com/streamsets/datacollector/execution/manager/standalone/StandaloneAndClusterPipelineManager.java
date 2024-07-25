package com.streamsets.datacollector.execution.manager.standalone;

import com.streamsets.datacollector.execution.EventListenerManager;
import com.streamsets.datacollector.execution.PipelineStateStore;
import com.streamsets.datacollector.execution.manager.PreviewerProvider;
import com.streamsets.datacollector.execution.manager.RunnerProvider;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.runner.explorer.ExplorerService;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.store.FragmentStoreTask;
import com.streamsets.datacollector.store.PipelineStoreTask;
import com.streamsets.datacollector.usagestats.StatsCollector;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.dc.execution.manager.standalone.ResourceManager;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import dagger.ObjectGraph;
import javax.inject.Inject;
import javax.inject.Named;

public class StandaloneAndClusterPipelineManager extends BasePipelineManager {
   @Inject
   RuntimeInfo runtimeInfo;
   @Inject
   Configuration configuration;
   @Inject
   PipelineStoreTask pipelineStore;
   @Inject
   FragmentStoreTask fragmentStore;
   @Inject
   PipelineStateStore pipelineStateStore;
   @Inject
   StageLibraryTask stageLibrary;
   @Inject
   @Named("managerExecutor")
   SafeScheduledExecutorService managerExecutor;
   @Inject
   RunnerProvider runnerProvider;
   @Inject
   PreviewerProvider previewerProvider;
   @Inject
   ResourceManager resourceManager;
   @Inject
   EventListenerManager eventListenerManager;
   @Inject
   StatsCollector statsCollector;
   @Inject
   ExplorerService explorerService;

   public StandaloneAndClusterPipelineManager(ObjectGraph objectGraph) {
      super(objectGraph);
   }

   public RuntimeInfo getRuntimeInfo() {
      return this.runtimeInfo;
   }

   public Configuration getConfiguration() {
      return this.configuration;
   }

   public PipelineStoreTask getPipelineStore() {
      return this.pipelineStore;
   }
   public FragmentStoreTask getFragmentStore() {
      return this.fragmentStore;
   }

   public PipelineStateStore getPipelineStateStore() {
      return this.pipelineStateStore;
   }

   public StageLibraryTask getStageLibrary() {
      return this.stageLibrary;
   }

   public SafeScheduledExecutorService getManagerExecutor() {
      return this.managerExecutor;
   }

   public RunnerProvider getRunnerProvider() {
      return this.runnerProvider;
   }

   public PreviewerProvider getPreviewerProvider() {
      return this.previewerProvider;
   }

   public ResourceManager getResourceManager() {
      return this.resourceManager;
   }

   public EventListenerManager getEventListenerManager() {
      return this.eventListenerManager;
   }

   public StatsCollector getStatsCollector() {
      return this.statsCollector;
   }

   public ExplorerService getExplorerService() {
      return this.explorerService;
   }
}
