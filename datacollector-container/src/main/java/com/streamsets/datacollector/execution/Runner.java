package com.streamsets.datacollector.execution;

import com.google.common.base.Preconditions;
import com.streamsets.datacollector.callback.CallbackInfo;
import com.streamsets.datacollector.callback.CallbackObjectType;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.execution.runner.common.PipelineRunnerException;
import com.streamsets.datacollector.runner.production.SourceOffset;
import com.streamsets.datacollector.store.PipelineStoreException;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.pipeline.api.StageException;
import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface Runner {
   String getName();

   String getRev();

   Map getConnections();

   String getPipelineTitle() throws PipelineException;

   PipelineConfiguration getPipelineConfiguration(String var1) throws PipelineException;

   PipelineConfiguration getPipelineConfigurationWithoutValidation() throws PipelineException;

   void resetOffset(String var1) throws PipelineException;

   SourceOffset getCommittedOffsets() throws PipelineException;

   void updateCommittedOffsets(SourceOffset var1) throws PipelineException;

   PipelineState getState() throws PipelineStoreException;

   void prepareForDataCollectorStart(String var1, List var2) throws PipelineException;

   void onDataCollectorStart(String var1, List var2) throws PipelineException, StageException;

   void onDataCollectorStop(String var1) throws PipelineException;

   void stop(String var1) throws PipelineException;

   void forceQuit(String var1) throws PipelineException;

   void prepareForStart(StartPipelineContext var1) throws PipelineException;

   void prepareForStop(String var1) throws PipelineException;

   void start(StartPipelineContext var1) throws PipelineException, StageException;

   void startAndCaptureSnapshot(StartPipelineContext var1, String var2, String var3, int var4, int var5) throws PipelineException, StageException;

   String captureSnapshot(String var1, String var2, String var3, int var4, int var5) throws PipelineException;

   String updateSnapshotLabel(String var1, String var2) throws PipelineException;

   Snapshot getSnapshot(String var1) throws PipelineException;

   List getSnapshotsInfo() throws PipelineException;

   void deleteSnapshot(String var1) throws PipelineException;

   List getHistory() throws PipelineStoreException;

   void deleteHistory() throws PipelineException;

   Object getMetrics() throws PipelineException;

   List getErrorRecords(String var1, int var2) throws PipelineRunnerException, PipelineStoreException;

   List getErrorMessages(String var1, int var2) throws PipelineRunnerException, PipelineStoreException;

   List getSampledRecords(String var1, int var2) throws PipelineRunnerException, PipelineStoreException;

   List getAlerts() throws PipelineException;

   boolean deleteAlert(String var1) throws PipelineException;

   Collection getSlaveCallbackList(CallbackObjectType var1);

   Map createStateAttributes() throws PipelineStoreException;

   void close();

   Map updateSlaveCallbackInfo(CallbackInfo var1);

   String getToken();

   int getRunnerCount();

   Runner getDelegatingRunner();

   default Runner getRunner(Class klass) {
      Preconditions.checkNotNull(klass, "klass cannot be NULL");

      for(Runner delegationRunner = this; delegationRunner != null; delegationRunner = delegationRunner.getDelegatingRunner()) {
         if (klass.isInstance(delegationRunner)) {
            return delegationRunner;
         }
      }

      return null;
   }

   public interface StartPipelineContext {
      String getUser();

      List getGroups();

      String getEmail();

      Map getRuntimeParameters();

      List getInterceptorConfigurations();

      MeteringParameters getMeteringParameters();
   }
}
