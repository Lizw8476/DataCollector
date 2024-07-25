package com.streamsets.datacollector.event.handler.remote;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.RuleDefinitions;
import com.streamsets.datacollector.event.dto.PipelineStartEvent;
import com.streamsets.datacollector.event.handler.DataCollector;
import com.streamsets.datacollector.execution.Runner;
import com.streamsets.datacollector.runner.production.SourceOffset;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.lib.security.acl.dto.Acl;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Future;
import java.util.function.Function;

public class ColonCompatibleRemoteDataCollector implements DataCollector {
   private RemoteDataCollector remoteDataCollector;

   public ColonCompatibleRemoteDataCollector(RemoteDataCollector dataCollector) {
      this.remoteDataCollector = dataCollector;
   }

   @VisibleForTesting
   String getCompatibleName(String pipelineName) {
      String name = pipelineName;

      try {
         if (!this.remoteDataCollector.getPipelineStoreTask().hasPipeline(pipelineName)) {
            String decodedName = decode(pipelineName);
            boolean b = this.remoteDataCollector.getPipelineStoreTask().hasPipeline(decodedName);
            if (b) {
               name = decodedName;
            }
         }

         return name;
      } catch (PipelineException var5) {
         throw new IllegalStateException(Utils.format("Unexpected exception {}", new Object[]{var5}), var5);
      }
   }

   private static String decode(String name) {
      return name.replaceAll("__", ":");
   }

   public void init() {
      this.remoteDataCollector.init();
   }

   public void start(Runner.StartPipelineContext context, PipelineStartEvent pipelineStartEvent) throws PipelineException, StageException {
      String newName = this.getCompatibleName(pipelineStartEvent.getName());
      pipelineStartEvent.setName(newName);
      this.remoteDataCollector.start(context, pipelineStartEvent);
   }

   public void stop(String user, String name, String rev) throws PipelineException {
      this.remoteDataCollector.stop(user, this.getCompatibleName(name), rev);
   }

   public void delete(String name, String rev) throws PipelineException {
      this.remoteDataCollector.delete(this.getCompatibleName(name), rev);
   }

   public void deleteHistory(String user, String name, String rev) throws PipelineException {
      this.remoteDataCollector.deleteHistory(user, this.getCompatibleName(name), rev);
   }

   public String savePipeline(String user, String name, String rev, String description, SourceOffset offset, PipelineConfiguration pipelineConfiguration, RuleDefinitions ruleDefinitions, Acl acl, Map metadata, Map connections) throws PipelineException {
      return this.remoteDataCollector.savePipeline(user, name, rev, description, offset, pipelineConfiguration, ruleDefinitions, acl, metadata, connections);
   }

   public void savePipelineRules(String name, String rev, RuleDefinitions ruleDefinitions) throws PipelineException {
      this.remoteDataCollector.savePipelineRules(this.getCompatibleName(name), rev, ruleDefinitions);
   }

   public void resetOffset(String user, String name, String rev) throws PipelineException {
      this.remoteDataCollector.resetOffset(user, this.getCompatibleName(name), rev);
   }

   public void validateConfigs(String user, String name, String rev, List interceptorConfs) throws PipelineException {
      this.remoteDataCollector.validateConfigs(user, this.getCompatibleName(name), rev, interceptorConfs);
   }

   public String previewConnection(String user, String name, String rev, long timeoutMillis, List interceptorConfs, Function afterActionsFunction, Map connections) {
      return this.remoteDataCollector.previewConnection(user, name, rev, timeoutMillis, interceptorConfs, afterActionsFunction, connections);
   }

   public String previewPipeline(String user, String name, String rev, int batches, int batchSize, boolean skipTargets, boolean skipLifecycleEvents, String stopStage, List stagesOverride, long timeoutMillis, boolean testOrigin, List interceptorConfs, Function afterActionsFunction, Map connections) throws PipelineException {
      return this.remoteDataCollector.previewPipeline(user, name, rev, batches, batchSize, skipTargets, skipLifecycleEvents, stopStage, stagesOverride, timeoutMillis, testOrigin, interceptorConfs, afterActionsFunction, connections);
   }

   public Future stopAndDelete(String user, String name, String rev, long forceStopMillis) throws PipelineException, StageException {
      return this.remoteDataCollector.stopAndDelete(user, this.getCompatibleName(name), rev, forceStopMillis);
   }

   public Collection getPipelines() throws PipelineException, IOException {
      return this.remoteDataCollector.getPipelines();
   }

   public int getPipelineCount() throws PipelineException {
      return this.remoteDataCollector.getPipelineCount();
   }

   public List getRemotePipelinesWithChanges() throws PipelineException {
      return this.remoteDataCollector.getRemotePipelinesWithChanges();
   }

   public List getUpdateRuntimeInfoEvents() throws PipelineException {
      return this.remoteDataCollector.getUpdateRuntimeInfoEvents();
   }

   public void syncAcl(Acl acl) throws PipelineException {
      this.remoteDataCollector.syncAcl(acl);
   }

   public void blobStore(String namespace, String id, long version, String content) throws StageException {
      this.remoteDataCollector.blobStore(namespace, id, version, content);
   }

   public void blobDelete(String namespace, String id) throws StageException {
      this.remoteDataCollector.blobDelete(namespace, id);
   }

   public void blobDelete(String namespace, String id, long version) throws StageException {
      this.remoteDataCollector.blobDelete(namespace, id, version);
   }

   public void storeConfiguration(Map newConfiguration) throws IOException {
      this.remoteDataCollector.storeConfiguration(newConfiguration);
   }

   public Runner getRunner(String name, String rev) throws PipelineException {
      return this.remoteDataCollector.getRunner(name, rev);
   }

   public List getRemotePipelines() throws PipelineException {
      return this.remoteDataCollector.getRemotePipelines();
   }
}
