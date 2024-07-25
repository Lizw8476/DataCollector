package com.streamsets.datacollector.execution;

import com.streamsets.datacollector.callback.CallbackInfo;
import com.streamsets.datacollector.callback.CallbackObjectType;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.execution.runner.common.PipelineRunnerException;
import com.streamsets.datacollector.runner.production.SourceOffset;
import com.streamsets.datacollector.security.GroupsInScope;
import com.streamsets.datacollector.store.PipelineStoreException;
import com.streamsets.datacollector.usagestats.StatsCollector;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.pipeline.api.StageException;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StatsCollectorRunner implements Runner {
   private static final Logger LOG = LoggerFactory.getLogger(StatsCollectorRunner.class);
   private final Runner runner;
   private final StatsCollector statsCollector;

   public StatsCollectorRunner(Runner runner, StatsCollector statsCollector) {
      this.runner = runner;
      this.statsCollector = statsCollector;
   }

   public StatsCollector getStatsCollector() {
      return this.statsCollector;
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
      this.runner.onDataCollectorStart(user, groups);

      try {
         this.statsCollector.startPipeline(this.getPipelineConfiguration(user));
      } catch (PipelineException var4) {
         LOG.error("Can't start anonymous stats collection for pipeline.");
      }

   }

   public void onDataCollectorStop(String user) throws PipelineException {
      this.runner.onDataCollectorStop(user);

      try {
         PipelineConfiguration pc;
         if ((Boolean)Optional.ofNullable(GroupsInScope.getUserInScope()).map((u) -> {
            return !u.isAnonymous();
         }).orElse(false)) {
            pc = this.getPipelineConfiguration(user);
         } else {
            pc = this.getPipelineConfigurationWithoutValidation();
         }

         this.statsCollector.stopPipeline(pc);
      } catch (PipelineException var3) {
         LOG.error("Can't stop anonymous stats collection for pipeline.");
      }

   }

   public void stop(String user) throws PipelineException {
      this.runner.stop(user);

      try {
         this.statsCollector.stopPipeline(this.getPipelineConfigurationWithoutValidation());
      } catch (PipelineException var3) {
         LOG.error("Can't stop anonymous stats collection for pipeline.");
      }

   }

   public void forceQuit(String user) throws PipelineException {
      this.runner.forceQuit(user);

      try {
         this.statsCollector.stopPipeline(this.getPipelineConfigurationWithoutValidation());
      } catch (PipelineException var3) {
         LOG.error("Can't force stop anonymous stats collection for pipeline.");
      }

   }

   public void prepareForStart(Runner.StartPipelineContext context) throws PipelineException {
      this.runner.prepareForStart(context);
   }

   public void prepareForStop(String user) throws PipelineException {
      this.runner.prepareForStop(user);
   }

   public void start(Runner.StartPipelineContext context) throws PipelineException, StageException {
      PipelineConfiguration pipelineConfiguration = this.getPipelineConfigurationWithoutValidation();
      this.statsCollector.registerPipeline(pipelineConfiguration, this.runner.getRev(), context.getMeteringParameters());
      this.runner.start(context);

      try {
         this.statsCollector.startPipeline(this.getPipelineConfiguration(context.getUser()));
      } catch (PipelineException var4) {
         LOG.error("Can't start anonymous stats collection for pipeline.");
      }

   }

   public void startAndCaptureSnapshot(Runner.StartPipelineContext context, String snapshotName, String snapshotLabel, int batches, int batchSize) throws PipelineException, StageException {
      PipelineConfiguration pipelineConfiguration = this.getPipelineConfigurationWithoutValidation();
      this.statsCollector.registerPipeline(pipelineConfiguration, this.runner.getRev(), context.getMeteringParameters());
      this.runner.startAndCaptureSnapshot(context, snapshotName, snapshotLabel, batches, batchSize);

      try {
         this.statsCollector.startPipeline(this.getPipelineConfiguration(context.getUser()));
      } catch (PipelineException var8) {
         LOG.error("Can't start anonymous stats collection for pipeline.");
      }

   }

   public String captureSnapshot(String user, String snapshotName, String snapshotLabel, int batches, int batchSize) throws PipelineException {
      return this.runner.captureSnapshot(user, snapshotName, snapshotLabel, batches, batchSize);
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

   public List getAlerts() throws PipelineException {
      return this.runner.getAlerts();
   }

   public boolean deleteAlert(String alertId) throws PipelineException {
      return this.runner.deleteAlert(alertId);
   }

   public Collection getSlaveCallbackList(CallbackObjectType callbackObjectType) {
      return this.runner.getSlaveCallbackList(callbackObjectType);
   }

   public Map createStateAttributes() throws PipelineStoreException {
      return this.runner.createStateAttributes();
   }

   public void close() {
      this.runner.close();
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

   public Runner getDelegatingRunner() {
      return this.runner;
   }
}
