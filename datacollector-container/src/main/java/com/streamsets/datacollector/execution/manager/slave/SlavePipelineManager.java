package com.streamsets.datacollector.execution.manager.slave;

import com.streamsets.datacollector.execution.EventListenerManager;
import com.streamsets.datacollector.execution.Manager;
import com.streamsets.datacollector.execution.PipelineState;
import com.streamsets.datacollector.execution.PipelineStateStore;
import com.streamsets.datacollector.execution.PipelineStatus;
import com.streamsets.datacollector.execution.Previewer;
import com.streamsets.datacollector.execution.Runner;
import com.streamsets.datacollector.execution.StateEventListener;
import com.streamsets.datacollector.execution.manager.RunnerProvider;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.main.SlaveRuntimeInfo;
import com.streamsets.datacollector.metrics.MetricsConfigurator;
import com.streamsets.datacollector.runner.explorer.Explorer;
import com.streamsets.datacollector.store.PipelineStoreException;
import com.streamsets.datacollector.task.AbstractTask;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import dagger.ObjectGraph;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import javax.inject.Inject;
import javax.inject.Named;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SlavePipelineManager extends AbstractTask implements Manager {
   private static final Logger LOG = LoggerFactory.getLogger(SlavePipelineManager.class);
   private static final String SLAVE_MANAGER = "SlaveManager";
   private final ObjectGraph objectGraph;
   @Inject
   RuntimeInfo runtimeInfo;
   @Inject
   Configuration configuration;
   @Inject
   PipelineStateStore pipelineStateStore;
   @Inject
   @Named("runnerExecutor")
   SafeScheduledExecutorService runnerExecutor;
   @Inject
   RunnerProvider runnerProvider;
   @Inject
   EventListenerManager eventListenerManager;
   private Runner runner;

   public SlavePipelineManager(ObjectGraph objectGraph) {
      super("SlaveManager");
      this.objectGraph = objectGraph;
      this.objectGraph.inject(this);
      MetricsConfigurator.registerJmxMetrics(this.runtimeInfo.getMetrics());
   }

   public Previewer createPreviewer(String user, String name, String rev, List interceptorConfs, Function afterActionsFunction, boolean remote, boolean onlySchema, Map connections) {
      throw new UnsupportedOperationException();
   }

   public Previewer getPreviewer(String previewerId) {
      throw new UnsupportedOperationException();
   }

   public Runner getRunner(String name, String rev) throws PipelineStoreException {
      if (this.runner != null && this.runner.getName().equals(name) && this.runner.getRev().equals(rev)) {
         return this.runner;
      } else if (this.runner != null) {
         throw new IllegalStateException(Utils.format("Cannot create runner for '{}::{}', only one runner allowed in a slave SDC", new Object[]{name, rev}));
      } else {
         this.runner = this.runnerProvider.createRunner(name, rev, this.objectGraph, null);
         Map attributes = new HashMap();
         attributes.put("IS_REMOTE_PIPELINE", ((SlaveRuntimeInfo)this.runtimeInfo).isRemotePipeline());
         this.pipelineStateStore.saveState("", name, rev, PipelineStatus.EDITED, null, attributes, ExecutionMode.SLAVE, null, 0, 0L);
         return this.runner;
      }
   }

   public List getPipelines() throws PipelineStoreException {
      List pipelineStates = new ArrayList(1);
      if (this.runner != null) {
         pipelineStates.add(this.runner.getState());
      }

      return pipelineStates;
   }

   public int getPipelineCount() throws PipelineException {
      return this.runner == null ? 0 : 1;
   }

   public PipelineState getPipelineState(String name, String rev) throws PipelineStoreException {
      return this.runner.getState();
   }

   public PipelineState getPipelineStateFromRunHistory(String jobId, String jobRunCount) {
      return null;
   }

   public boolean isPipelineActive(String name, String rev) throws PipelineStoreException {
      return this.runner == null ? false : this.runner.getState().getStatus().isActive();
   }

   public void stopTask() {
      if (this.runner != null) {
         try {
            this.runner.onDataCollectorStop("");
         } catch (Exception var2) {
            LOG.error(Utils.format("Cannot stop runner for pipeline '{}::{}' due to '{}'", new Object[]{this.runner.getName(), this.runner.getRev(), var2}), var2);
         }
      }

   }

   public boolean isRemotePipeline(String name, String rev) throws PipelineStoreException {
      throw new UnsupportedOperationException();
   }

   public void addStateEventListener(StateEventListener listener) {
      throw new UnsupportedOperationException();
   }

   public Explorer getExplorer(String user, String pipelineId, String rev, String stageId) {
      throw new UnsupportedOperationException();
   }

   public Explorer getExplorer(String explorerId) {
      throw new UnsupportedOperationException();
   }
}
