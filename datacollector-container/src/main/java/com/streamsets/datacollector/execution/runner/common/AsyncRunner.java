package com.streamsets.datacollector.execution.runner.common;

import com.streamsets.datacollector.callback.CallbackInfo;
import com.streamsets.datacollector.callback.CallbackObjectType;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.execution.PipelineInfo;
import com.streamsets.datacollector.execution.PipelineState;
import com.streamsets.datacollector.execution.Runner;
import com.streamsets.datacollector.execution.Snapshot;
import com.streamsets.datacollector.runner.Pipeline;
import com.streamsets.datacollector.runner.production.SourceOffset;
import com.streamsets.datacollector.store.PipelineStoreException;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import javax.inject.Inject;
import javax.inject.Named;

public class AsyncRunner implements Runner, PipelineInfo {
   private final Runner runner;
   private final SafeScheduledExecutorService runnerExecutor;
   private final SafeScheduledExecutorService runnerStopExecutor;

   @Inject
   public AsyncRunner(Runner runner, @Named("runnerExecutor") SafeScheduledExecutorService runnerExecutor, @Named("runnerStopExecutor") SafeScheduledExecutorService runnerStopExecutor) {
      this.runner = runner;
      this.runnerExecutor = runnerExecutor;
      this.runnerStopExecutor = runnerStopExecutor;
   }

   public String getName() {
      return this.runner.getName();
   }

   public String getRev() {
      return this.runner.getRev();
   }

   public Map getConnections() {
      return this.runner.getConnections();
   }

   public String getPipelineTitle() throws PipelineException {
      return this.runner.getPipelineTitle();
   }

   public PipelineConfiguration getPipelineConfiguration(String user) throws PipelineException {
      return this.runner.getPipelineConfiguration(user);
   }

   public PipelineConfiguration getPipelineConfigurationWithoutValidation() throws PipelineException {
      return this.runner.getPipelineConfigurationWithoutValidation();
   }

   public void resetOffset(String user) throws PipelineException {
      this.runner.resetOffset(user);
   }

   public SourceOffset getCommittedOffsets() throws PipelineException {
      return this.runner.getCommittedOffsets();
   }

   public void updateCommittedOffsets(SourceOffset sourceOffset) throws PipelineException {
      this.runner.updateCommittedOffsets(sourceOffset);
   }

   public PipelineState getState() throws PipelineStoreException {
      return this.runner.getState();
   }

   public void prepareForDataCollectorStart(String user, List groups) throws PipelineException {
      this.runner.prepareForDataCollectorStart(user, groups);
   }

   public void onDataCollectorStart(String user, List groups) throws PipelineException, StageException {
      Callable callable = () -> {
         this.runner.onDataCollectorStart(user, groups);
         return null;
      };
      this.runnerExecutor.submit(callable);
   }

   public void onDataCollectorStop(String user) throws PipelineException {
      this.runner.onDataCollectorStop(user);
   }

   public void stop(String user) throws PipelineException {
      this.runner.prepareForStop(user);
      Callable callable = () -> {
         this.runner.stop(user);
         return null;
      };
      this.runnerStopExecutor.submit(callable);
   }

   public void forceQuit(String user) throws PipelineException {
      Callable callable = () -> {
         this.runner.forceQuit(user);
         return null;
      };
      this.runnerStopExecutor.submit(callable);
   }

   public void prepareForStart(Runner.StartPipelineContext context) throws PipelineStoreException, PipelineRunnerException {
      throw new UnsupportedOperationException("This method is not supported for AsyncRunner. Call start() instead.");
   }

   public synchronized void start(Runner.StartPipelineContext context) throws PipelineException, StageException {
      this.runner.prepareForStart(context);
      Callable callable = () -> {
         this.runner.start(context);
         return null;
      };
      this.runnerExecutor.submit(callable);
   }

   public void startAndCaptureSnapshot(Runner.StartPipelineContext context, String snapshotName, String snapshotLabel, int batches, int batchSize) throws PipelineException, StageException {
      if (batchSize <= 0) {
         throw new PipelineRunnerException(ContainerError.CONTAINER_0107, new Object[]{batchSize});
      } else {
         this.runner.prepareForStart(context);
         Callable callable = () -> {
            this.runner.startAndCaptureSnapshot(context, snapshotName, snapshotLabel, batches, batchSize);
            return null;
         };
         this.runnerExecutor.submit(callable);
      }
   }

   public String captureSnapshot(String user, String name, String label, int batches, int batchSize) throws PipelineException {
      return this.runner.captureSnapshot(user, name, label, batches, batchSize);
   }

   public String updateSnapshotLabel(String snapshotName, String snapshotLabel) throws PipelineException {
      return this.runner.updateSnapshotLabel(snapshotName, snapshotLabel);
   }

   public Snapshot getSnapshot(String id) throws PipelineException {
      return this.runner.getSnapshot(id);
   }

   public List getSnapshotsInfo() throws PipelineException {
      return this.runner.getSnapshotsInfo();
   }

   public void deleteSnapshot(String id) throws PipelineException {
      this.runner.deleteSnapshot(id);
   }

   public List getHistory() throws PipelineStoreException {
      return this.runner.getHistory();
   }

   public void deleteHistory() throws PipelineException {
      this.runner.deleteHistory();
   }

   public Object getMetrics() throws PipelineException {
      return this.runner.getMetrics();
   }

   public List getErrorRecords(String stage, int max) throws PipelineRunnerException, PipelineStoreException {
      return this.runner.getErrorRecords(stage, max);
   }

   public List getErrorMessages(String stage, int max) throws PipelineRunnerException, PipelineStoreException {
      return this.runner.getErrorMessages(stage, max);
   }

   public List getSampledRecords(String sampleId, int max) throws PipelineRunnerException, PipelineStoreException {
      return this.runner.getSampledRecords(sampleId, max);
   }

   public boolean deleteAlert(String alertId) throws PipelineException {
      return this.runner.deleteAlert(alertId);
   }

   public List getAlerts() throws PipelineException {
      return this.runner.getAlerts();
   }

   public void close() {
      this.runner.close();
   }

   public Collection getSlaveCallbackList(CallbackObjectType callbackObjectType) {
      return this.runner.getSlaveCallbackList(callbackObjectType);
   }

   public Map createStateAttributes() throws PipelineStoreException {
      return this.runner.createStateAttributes();
   }

   public Pipeline getPipeline() {
      if (this.runner instanceof PipelineInfo) {
         return ((PipelineInfo)this.runner).getPipeline();
      } else {
         throw new UnsupportedOperationException(Utils.format("Runner '{}' does not support retrieval of  pipeline", new Object[]{this.runner.getClass().getName()}));
      }
   }

   public Map updateSlaveCallbackInfo(CallbackInfo callbackInfo) {
      return this.runner.updateSlaveCallbackInfo(callbackInfo);
   }

   public String getToken() {
      return this.runner.getToken();
   }

   public int getRunnerCount() {
      return this.runner.getRunnerCount();
   }

   public void prepareForStop(String user) {
      throw new UnsupportedOperationException("This method is not supported for AsyncRunner. Call stop() instead.");
   }

   public Runner getDelegatingRunner() {
      return this.runner;
   }
}
