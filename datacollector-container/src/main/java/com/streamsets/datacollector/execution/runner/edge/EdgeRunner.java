package com.streamsets.datacollector.execution.runner.edge;

import com.streamsets.datacollector.callback.CallbackInfo;
import com.streamsets.datacollector.callback.CallbackObjectType;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.creation.PipelineBeanCreator;
import com.streamsets.datacollector.execution.AbstractRunner;
import com.streamsets.datacollector.execution.PipelineStatus;
import com.streamsets.datacollector.execution.Runner;
import com.streamsets.datacollector.execution.Snapshot;
import com.streamsets.datacollector.execution.StateListener;
import com.streamsets.datacollector.restapi.bean.BeanHelper;
import com.streamsets.datacollector.restapi.bean.PipelineStateJson;
import com.streamsets.datacollector.runner.production.SourceOffset;
import com.streamsets.datacollector.util.EdgeUtil;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.dc.execution.manager.standalone.ThreadUsage;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.StageException;
import dagger.ObjectGraph;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EdgeRunner extends AbstractRunner implements StateListener {
   private static final Logger LOG = LoggerFactory.getLogger(EdgeRunner.class);
   private String pipelineTitle = null;

   public EdgeRunner(String name, String rev, ObjectGraph objectGraph) {
      super(name, rev);
      objectGraph.inject(this);
      PipelineBeanCreator.prepareForConnections(this.getConfiguration(), this.getRuntimeInfo());
   }

   public String getPipelineTitle() {
      return this.pipelineTitle;
   }

   public void resetOffset(String user) throws PipelineException {
      PipelineConfiguration pipelineConfiguration = this.getPipelineConfiguration(user);
      EdgeUtil.resetOffset(pipelineConfiguration);
   }

   public SourceOffset getCommittedOffsets() {
      return null;
   }

   public void updateCommittedOffsets(SourceOffset sourceOffset) {
   }

   public void prepareForDataCollectorStart(String user, List groups) {
   }

   public void onDataCollectorStart(String user, List groups) {
   }

   public void onDataCollectorStop(String user) {
   }

   public void stop(String user) throws PipelineException {
      PipelineConfiguration pipelineConfiguration = this.getPipelineConfiguration(user);
      PipelineStateJson currentState = EdgeUtil.getEdgePipelineState(pipelineConfiguration);
      PipelineStateJson toState;
      if (currentState != null && !currentState.getPipelineState().getStatus().isActive()) {
         LOG.warn("Pipeline {}:{} is already in stopped state {}", new Object[]{this.getName(), this.getRev(), currentState.getPipelineState().getStatus()});
         toState = currentState;
      } else {
         Runner.StartPipelineContext startPipelineContext = this.getStartPipelineContext();
         toState = EdgeUtil.stopEdgePipeline(pipelineConfiguration, startPipelineContext != null ? startPipelineContext.getRuntimeParameters() : null);
      }

      if (toState != null) {
         this.getPipelineStateStore().saveState(user, this.getName(), this.getRev(), BeanHelper.unwrapState(toState.getStatus()), toState.getMessage(), toState.getAttributes(), ExecutionMode.EDGE, toState.getMetrics(), toState.getRetryAttempt(), toState.getNextRetryTimeStamp());
         this.getEventListenerManager().broadcastStateChange(currentState != null ? currentState.getPipelineState() : toState.getPipelineState(), toState.getPipelineState(), ThreadUsage.STANDALONE, null);
      }

   }

   public void forceQuit(String user) {
   }

   public void prepareForStart(Runner.StartPipelineContext context) throws PipelineException {
      this.setStartPipelineContext(context);
      PipelineConfiguration pipelineConfiguration = this.getPipelineConfiguration(context.getUser());
      PipelineStateJson currentState = EdgeUtil.getEdgePipelineState(pipelineConfiguration);
      PipelineStateJson toState;
      if (currentState != null && currentState.getPipelineState().getStatus().isActive()) {
         LOG.warn("Pipeline {}:{} is already in active state {}", new Object[]{this.getName(), this.getRev(), currentState.getPipelineState().getStatus()});
         toState = currentState;
      } else {
         EdgeUtil.publishEdgePipeline(pipelineConfiguration, null);
         toState = EdgeUtil.startEdgePipeline(pipelineConfiguration, context.getRuntimeParameters());
      }

      if (toState != null) {
         this.getPipelineStateStore().saveState(context.getUser(), this.getName(), this.getRev(), BeanHelper.unwrapState(toState.getStatus()), toState.getMessage(), toState.getAttributes(), ExecutionMode.EDGE, toState.getMetrics(), toState.getRetryAttempt(), toState.getNextRetryTimeStamp());
         this.getEventListenerManager().broadcastStateChange(currentState != null ? currentState.getPipelineState() : toState.getPipelineState(), toState.getPipelineState(), ThreadUsage.STANDALONE, null);
      }

   }

   public void prepareForStop(String user) {
   }

   public void start(Runner.StartPipelineContext context) throws PipelineException, StageException {
   }

   public void startAndCaptureSnapshot(Runner.StartPipelineContext context, String snapshotName, String snapshotLabel, int batches, int batchSize) {
   }

   public String captureSnapshot(String user, String snapshotName, String snapshotLabel, int batches, int batchSize) {
      return null;
   }

   public String updateSnapshotLabel(String snapshotName, String snapshotLabel) {
      return null;
   }

   public Snapshot getSnapshot(String id) {
      return null;
   }

   public List getSnapshotsInfo() {
      return null;
   }

   public void deleteSnapshot(String id) {
   }

   public Object getMetrics() throws PipelineException {
      PipelineConfiguration pipelineConfiguration = this.getPipelineConfiguration(null);
      return EdgeUtil.getEdgePipelineMetrics(pipelineConfiguration);
   }

   public List getErrorRecords(String stage, int max) {
      return null;
   }

   public List getErrorMessages(String stage, int max) {
      return null;
   }

   public List getSampledRecords(String sampleId, int max) {
      return null;
   }

   public List getAlerts() {
      return null;
   }

   public boolean deleteAlert(String alertId) {
      return false;
   }

   public Collection getSlaveCallbackList(CallbackObjectType callbackObjectType) {
      return null;
   }

   public void close() {
   }

   public Map updateSlaveCallbackInfo(CallbackInfo callbackInfo) {
      return null;
   }

   public String getToken() {
      return null;
   }

   public int getRunnerCount() {
      return 0;
   }

   public void stateChanged(PipelineStatus pipelineStatus, String message, Map attributes) {
   }

   public Runner getDelegatingRunner() {
      return null;
   }
}
