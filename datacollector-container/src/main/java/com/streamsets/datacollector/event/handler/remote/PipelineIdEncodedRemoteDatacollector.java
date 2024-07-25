package com.streamsets.datacollector.event.handler.remote;

import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.RuleDefinitions;
import com.streamsets.datacollector.event.dto.PipelineStartEvent;
import com.streamsets.datacollector.event.handler.DataCollector;
import com.streamsets.datacollector.execution.Runner;
import com.streamsets.datacollector.runner.production.SourceOffset;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.lib.security.acl.dto.Acl;
import com.streamsets.pipeline.api.StageException;
import java.io.IOException;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Future;
import java.util.function.Function;

public class PipelineIdEncodedRemoteDatacollector implements DataCollector {
   private DataCollector remoteDataCollector;

   public PipelineIdEncodedRemoteDatacollector(DataCollector remoteDataCollector) {
      this.remoteDataCollector = remoteDataCollector;
   }

   public void init() {
      this.remoteDataCollector.init();
   }

   public void start(Runner.StartPipelineContext context, PipelineStartEvent pipelineStartEvent) throws PipelineException, StageException {
      String newName = replaceColonWithDoubleUnderscore(pipelineStartEvent.getName());
      pipelineStartEvent.setName(newName);
      this.remoteDataCollector.start(context, pipelineStartEvent);
   }

   public void stop(String user, String name, String rev) throws PipelineException {
      this.remoteDataCollector.stop(user, replaceColonWithDoubleUnderscore(name), rev);
   }

   public void delete(String name, String rev) throws PipelineException {
      this.remoteDataCollector.delete(replaceColonWithDoubleUnderscore(name), rev);
   }

   public void deleteHistory(String user, String name, String rev) throws PipelineException {
      this.remoteDataCollector.deleteHistory(user, replaceColonWithDoubleUnderscore(name), rev);
   }

   public String savePipeline(String user, String name, String rev, String description, SourceOffset offset, PipelineConfiguration pipelineConfiguration, RuleDefinitions ruleDefinitions, Acl acl, Map metadata, Map connections) throws PipelineException {
      Map attribs = new HashMap();
      attribs.put("IS_REMOTE_PIPELINE", true);
      attribs.put("SCH_GENERATED_PIPELINE_NAME", name);
      return this.remoteDataCollector.savePipeline(user, replaceColonWithDoubleUnderscore(name), rev, description, offset, pipelineConfiguration, ruleDefinitions, acl, attribs, connections);
   }

   public void savePipelineRules(String name, String rev, RuleDefinitions ruleDefinitions) throws PipelineException {
      this.remoteDataCollector.savePipelineRules(replaceColonWithDoubleUnderscore(name), rev, ruleDefinitions);
   }

   public void resetOffset(String user, String name, String rev) throws PipelineException {
      this.remoteDataCollector.resetOffset(user, replaceColonWithDoubleUnderscore(name), rev);
   }

   public void validateConfigs(String user, String name, String rev, List interceptorConfs) throws PipelineException {
      this.remoteDataCollector.validateConfigs(user, replaceColonWithDoubleUnderscore(name), rev, interceptorConfs);
   }

   public Future stopAndDelete(String user, String name, String rev, long forceStopMillis) throws PipelineException, StageException {
      return this.remoteDataCollector.stopAndDelete(user, replaceColonWithDoubleUnderscore(name), rev, forceStopMillis);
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

   public String previewConnection(String user, String name, String rev, long timeoutMillis, List interceptorConfs, Function afterActionsFunction, Map connections) {
      return this.remoteDataCollector.previewConnection(user, name, rev, timeoutMillis, interceptorConfs, afterActionsFunction, connections);
   }

   public String previewPipeline(String user, String name, String rev, int batches, int batchSize, boolean skipTargets, boolean skipLifecycleEvents, String stopStage, List stagesOverride, long timeoutMillis, boolean testOrigin, List interceptorConfs, Function afterActionsFunction, Map connections) throws PipelineException {
      return this.remoteDataCollector.previewPipeline(user, name, rev, batches, batchSize, skipTargets, skipLifecycleEvents, stopStage, stagesOverride, timeoutMillis, testOrigin, interceptorConfs, afterActionsFunction, connections);
   }

   static String replaceColonWithDoubleUnderscore(String name) {
      return name.replaceAll(":", "__");
   }

   public Runner getRunner(String name, String rev) throws PipelineException {
      return this.remoteDataCollector.getRunner(replaceColonWithDoubleUnderscore(name), rev);
   }

   public List getRemotePipelines() throws PipelineException {
      return this.remoteDataCollector.getRemotePipelines();
   }
}
