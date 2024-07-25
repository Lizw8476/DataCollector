package com.streamsets.datacollector.store;

import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.PipelineFragmentConfiguration;
import com.streamsets.datacollector.config.RuleDefinitions;
import com.streamsets.datacollector.execution.StateEventListener;
import com.streamsets.datacollector.restapi.bean.PipelineEnvelopeJson;
import com.streamsets.datacollector.task.Task;
import com.streamsets.datacollector.usagestats.StatsCollector;
import com.streamsets.datacollector.util.PipelineException;
import java.util.List;
import java.util.Map;

public class StatsCollectorPipelineStoreTask implements PipelineStoreTask {
   private final PipelineStoreTask store;
   private final StatsCollector statsCollector;

   public StatsCollectorPipelineStoreTask(PipelineStoreTask store, StatsCollector statsCollector) {
      this.store = store;
      this.statsCollector = statsCollector;
   }

   public PipelineConfiguration create(String user, String pipelineId, String pipelineTitle, String description, boolean isRemote, boolean draft, Map metadata) throws PipelineException {
      this.statsCollector.createPipeline(pipelineId);
      return this.store.create(user, pipelineId, pipelineTitle, description, isRemote, draft, metadata);
   }

   public void delete(String name) throws PipelineException {
      this.store.delete(name);
   }

   public List getPipelines() throws PipelineStoreException {
      return this.store.getPipelines();
   }

   public PipelineInfo getInfo(String name) throws PipelineException {
      return this.store.getInfo(name);
   }

   public List getHistory(String name) throws PipelineException {
      return this.store.getHistory(name);
   }

   public PipelineConfiguration save(String user, String name, String tag, String tagDescription, PipelineConfiguration pipeline, boolean encryptCredentials) throws PipelineException {
      return this.store.save(user, name, tag, tagDescription, pipeline, encryptCredentials);
   }

   public PipelineConfiguration load(String name, String tagOrRev) throws PipelineException {
      return this.store.load(name, tagOrRev);
   }

   public boolean hasPipeline(String name) throws PipelineException {
      return this.store.hasPipeline(name);
   }

   public RuleDefinitions retrieveRules(String name, String tagOrRev) throws PipelineException {
      return this.store.retrieveRules(name, tagOrRev);
   }

   public RuleDefinitions storeRules(String pipelineName, String tag, RuleDefinitions ruleDefinitions, boolean draft) throws PipelineException {
      return this.store.storeRules(pipelineName, tag, ruleDefinitions, draft);
   }

   public boolean deleteRules(String name) throws PipelineException {
      return this.store.deleteRules(name);
   }

   public boolean isRemotePipeline(String name, String rev) throws PipelineStoreException {
      return this.store.isRemotePipeline(name, rev);
   }

   public void saveUiInfo(String name, String rev, Map uiInfo) throws PipelineException {
      this.store.saveUiInfo(name, rev, uiInfo);
   }

   public PipelineConfiguration saveMetadata(String user, String name, String rev, Map metadata) throws PipelineException {
      return this.store.saveMetadata(user, name, rev, metadata);
   }

   public void registerStateListener(StateEventListener stateListener) {
      this.store.registerStateListener(stateListener);
   }

   public PipelineFragmentConfiguration createPipelineFragment(String user, String pipelineId, String pipelineTitle, String description, boolean draft) throws PipelineException {
      return this.store.createPipelineFragment(user, pipelineId, pipelineTitle, description, draft);
   }

   public String getName() {
      return this.store.getName();
   }

   public void init() {
      this.store.init();
   }

   public void run() {
      this.store.run();
   }

   public void waitWhileRunning() throws InterruptedException {
      this.store.waitWhileRunning();
   }

   public void stop() {
      this.store.stop();
   }

   public Task.Status getStatus() {
      return this.store.getStatus();
   }

   public List getSamplePipelines() throws PipelineStoreException {
      return this.store.getSamplePipelines();
   }

   public PipelineEnvelopeJson loadSamplePipeline(String samplePipelineId) throws PipelineException {
      return this.store.loadSamplePipeline(samplePipelineId);
   }
}
