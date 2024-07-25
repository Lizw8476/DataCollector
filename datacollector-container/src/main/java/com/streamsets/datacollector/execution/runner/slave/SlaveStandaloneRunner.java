package com.streamsets.datacollector.execution.runner.slave;

import com.streamsets.datacollector.callback.CallbackInfo;
import com.streamsets.datacollector.callback.CallbackObjectType;
import com.streamsets.datacollector.callback.CallbackServerErrorEventListener;
import com.streamsets.datacollector.callback.CallbackServerMetricsEventListener;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.execution.EventListenerManager;
import com.streamsets.datacollector.execution.PipelineInfo;
import com.streamsets.datacollector.execution.PipelineState;
import com.streamsets.datacollector.execution.Runner;
import com.streamsets.datacollector.execution.Snapshot;
import com.streamsets.datacollector.execution.runner.common.Constants;
import com.streamsets.datacollector.execution.runner.common.PipelineRunnerException;
import com.streamsets.datacollector.execution.runner.standalone.StandaloneRunner;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.masking.PIIMasker;
import com.streamsets.datacollector.runner.Pipeline;
import com.streamsets.datacollector.runner.production.SourceOffset;
import com.streamsets.datacollector.store.PipelineStoreException;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.pipeline.api.StageException;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import org.slf4j.MDC;

public class SlaveStandaloneRunner implements Runner, PipelineInfo {
   private final StandaloneRunner standaloneRunner;
   private final Configuration configuration;
   private final RuntimeInfo runtimeInfo;
   private final EventListenerManager eventListenerManager;

   @Inject
   public SlaveStandaloneRunner(StandaloneRunner standaloneRunner, Configuration configuration, RuntimeInfo runtimeInfo, EventListenerManager eventListenerManager) {
      this.standaloneRunner = standaloneRunner;
      this.configuration = configuration;
      this.runtimeInfo = runtimeInfo;
      this.eventListenerManager = eventListenerManager;
   }

   public String getName() {
      return this.standaloneRunner.getName();
   }

   public String getRev() {
      return this.standaloneRunner.getRev();
   }

   public Map getConnections() {
      return this.standaloneRunner.getConnections();
   }

   public String getPipelineTitle() throws PipelineException {
      return this.standaloneRunner.getPipelineTitle();
   }

   public PipelineConfiguration getPipelineConfiguration(String user) throws PipelineException {
      return this.standaloneRunner.getPipelineConfiguration(user);
   }

   public PipelineConfiguration getPipelineConfigurationWithoutValidation() throws PipelineException {
      return this.standaloneRunner.getPipelineConfigurationWithoutValidation();
   }

   public void resetOffset(String user) {
      throw new UnsupportedOperationException();
   }

   public SourceOffset getCommittedOffsets() throws PipelineException {
      throw new UnsupportedOperationException();
   }

   public void updateCommittedOffsets(SourceOffset sourceOffset) throws PipelineException {
      throw new UnsupportedOperationException();
   }

   public PipelineState getState() throws PipelineStoreException {
      return this.standaloneRunner.getState();
   }

   public void prepareForDataCollectorStart(String user, List groups) throws PipelineStoreException, PipelineRunnerException {
      throw new UnsupportedOperationException();
   }

   public void onDataCollectorStart(String user, List groups) throws PipelineException, StageException {
      throw new UnsupportedOperationException();
   }

   public void onDataCollectorStop(String user) throws PipelineException {
      this.standaloneRunner.onDataCollectorStop(user);
   }

   public void stop(String user) throws PipelineException {
      this.standaloneRunner.stop(user);
   }

   public void forceQuit(String user) throws PipelineException {
      throw new UnsupportedOperationException("ForceQuit is not supported in Slave Standalone mode");
   }

   public void prepareForStart(Runner.StartPipelineContext context) throws PipelineException {
      MDC.put("s-user", PIIMasker.maskIfNeededByHash(context.getUser()));
      injectPipelineInMDC(this.getPipelineTitle(), this.getName());
      this.standaloneRunner.prepareForStart(context);
   }

   public void start(Runner.StartPipelineContext context) throws PipelineException, StageException {
      String callbackServerURL = this.configuration.get("callback.server.url", Constants.CALLBACK_SERVER_URL_DEFAULT);
      String clusterToken = this.configuration.get("pipeline.cluster.token", null);
      if (callbackServerURL != null) {
         this.eventListenerManager.addMetricsEventListener(this.getName(), new CallbackServerMetricsEventListener(context.getUser(), this.getName(), this.getRev(), this.runtimeInfo, callbackServerURL, clusterToken, this.standaloneRunner.getToken()));
         this.standaloneRunner.addErrorListener(new CallbackServerErrorEventListener(context.getUser(), this.getName(), this.getRev(), this.runtimeInfo, callbackServerURL, clusterToken, this.standaloneRunner.getToken()));
         this.standaloneRunner.start(context);
      } else {
         throw new RuntimeException("No callback server URL is passed. SDC in Slave mode requires callback server URL (callback.server.url).");
      }
   }

   public void startAndCaptureSnapshot(Runner.StartPipelineContext context, String snapshotName, String snapshotLabel, int batches, int batchSize) throws PipelineException, StageException {
      this.standaloneRunner.captureSnapshot(context.getUser(), snapshotName, snapshotLabel, batches, batchSize);
   }

   public String captureSnapshot(String user, String snapshotName, String snapshotLabel, int batches, int batchSize) throws PipelineException {
      return this.standaloneRunner.captureSnapshot(user, snapshotName, snapshotLabel, batches, batchSize);
   }

   public String updateSnapshotLabel(String snapshotName, String snapshotLabel) throws PipelineException {
      return this.standaloneRunner.updateSnapshotLabel(snapshotName, snapshotLabel);
   }

   public Snapshot getSnapshot(String id) throws PipelineException {
      return this.standaloneRunner.getSnapshot(id);
   }

   public List getSnapshotsInfo() throws PipelineException {
      return this.standaloneRunner.getSnapshotsInfo();
   }

   public void deleteSnapshot(String id) throws PipelineException {
      this.standaloneRunner.deleteSnapshot(id);
   }

   public List getHistory() throws PipelineStoreException {
      return this.standaloneRunner.getHistory();
   }

   public void deleteHistory() {
      throw new UnsupportedOperationException();
   }

   public Object getMetrics() throws PipelineStoreException {
      return this.standaloneRunner.getMetrics();
   }

   public List getErrorRecords(String stage, int max) throws PipelineRunnerException, PipelineStoreException {
      return this.standaloneRunner.getErrorRecords(stage, max);
   }

   public List getErrorMessages(String stage, int max) throws PipelineRunnerException, PipelineStoreException {
      return this.standaloneRunner.getErrorMessages(stage, max);
   }

   public List getSampledRecords(String sampleId, int max) throws PipelineRunnerException, PipelineStoreException {
      return this.standaloneRunner.getSampledRecords(sampleId, max);
   }

   public boolean deleteAlert(String alertId) throws PipelineRunnerException, PipelineStoreException {
      return this.standaloneRunner.deleteAlert(alertId);
   }

   public List getAlerts() throws PipelineException {
      return this.standaloneRunner.getAlerts();
   }

   public void close() {
      this.standaloneRunner.close();
   }

   public Collection getSlaveCallbackList(CallbackObjectType callbackObjectType) {
      return this.standaloneRunner.getSlaveCallbackList(callbackObjectType);
   }

   public Map createStateAttributes() {
      return new HashMap();
   }

   public Pipeline getPipeline() {
      return this.standaloneRunner.getPipeline();
   }

   public Map updateSlaveCallbackInfo(CallbackInfo callbackInfo) {
      return this.standaloneRunner.updateSlaveCallbackInfo(callbackInfo);
   }

   public String getToken() {
      return this.standaloneRunner.getToken();
   }

   public int getRunnerCount() {
      return this.standaloneRunner.getRunnerCount();
   }

   public void prepareForStop(String user) throws PipelineException {
      MDC.put("s-user", PIIMasker.maskIfNeededByHash(user));
      injectPipelineInMDC(this.getPipelineTitle(), this.getName());
      this.standaloneRunner.prepareForStop(user);
   }

   public Runner getDelegatingRunner() {
      return this.standaloneRunner;
   }

   private static void injectPipelineInMDC(String pipelineTitle, String pipelineId) {
      MDC.put("s-entity", PIIMasker.maskIfNeededByDefaultValue(pipelineTitle) + "/" + PIIMasker.maskIfNeededByHash(pipelineId));
   }
}
