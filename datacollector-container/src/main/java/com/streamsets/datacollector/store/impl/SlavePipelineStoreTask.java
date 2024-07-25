package com.streamsets.datacollector.store.impl;

import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.PipelineFragmentConfiguration;
import com.streamsets.datacollector.config.RuleDefinitions;
import com.streamsets.datacollector.execution.StateEventListener;
import com.streamsets.datacollector.restapi.bean.PipelineEnvelopeJson;
import com.streamsets.datacollector.store.PipelineInfo;
import com.streamsets.datacollector.store.PipelineStoreException;
import com.streamsets.datacollector.store.PipelineStoreTask;
import com.streamsets.datacollector.task.Task;
import com.streamsets.datacollector.util.PipelineException;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class SlavePipelineStoreTask implements PipelineStoreTask {
   private final PipelineStoreTask pipelineStore;

   public SlavePipelineStoreTask(PipelineStoreTask pipelineStore) {
      this.pipelineStore = pipelineStore;
   }

   public PipelineConfiguration create(String user, String pipelineId, String pipelineTitle, String description, boolean isRemote, boolean draft, Map metadata) throws PipelineStoreException {
      throw new UnsupportedOperationException();
   }

   public void delete(String name) throws PipelineStoreException {
      throw new UnsupportedOperationException();
   }

   public List getPipelines() throws PipelineStoreException {
      return this.pipelineStore.getPipelines();
   }

   public PipelineInfo getInfo(String name) throws PipelineException {
      return this.pipelineStore.getInfo(name);
   }

   public List getHistory(String name) throws PipelineException {
      return this.pipelineStore.getHistory(name);
   }

   public PipelineConfiguration save(String name, String user, String tag, String tagDescription, PipelineConfiguration pipeline, boolean encryptCredentials) throws PipelineStoreException {
      throw new UnsupportedOperationException();
   }

   public PipelineConfiguration load(String name, String tagOrRev) throws PipelineException {
      return this.pipelineStore.load(name, tagOrRev);
   }

   public boolean hasPipeline(String name) throws PipelineException {
      return this.pipelineStore.hasPipeline(name);
   }

   public RuleDefinitions retrieveRules(String name, String tagOrRev) throws PipelineException {
      return this.pipelineStore.retrieveRules(name, tagOrRev);
   }

   public RuleDefinitions storeRules(String pipelineName, String tag, RuleDefinitions ruleDefinitions, boolean draft) throws PipelineException {
      return this.pipelineStore.storeRules(pipelineName, tag, ruleDefinitions, draft);
   }

   public boolean deleteRules(String name) throws PipelineException {
      return this.pipelineStore.deleteRules(name);
   }

   public String getName() {
      return "SlavePipelineStoreTask";
   }

   public void init() {
      this.pipelineStore.init();
   }

   public void run() {
      this.pipelineStore.run();
   }

   public void waitWhileRunning() throws InterruptedException {
      this.pipelineStore.waitWhileRunning();
   }

   public void stop() {
      this.pipelineStore.stop();
   }

   public Task.Status getStatus() {
      return this.pipelineStore.getStatus();
   }

   public void saveUiInfo(String name, String rev, Map uiInfo) throws PipelineStoreException {
   }

   public PipelineConfiguration saveMetadata(String user, String name, String rev, Map metadata) throws PipelineStoreException {
      return null;
   }

   public void registerStateListener(StateEventListener stateListener) {
   }

   public boolean isRemotePipeline(String name, String rev) throws PipelineStoreException {
      return false;
   }

   public PipelineFragmentConfiguration createPipelineFragment(String user, String pipelineId, String pipelineTitle, String description, boolean draft) throws PipelineException {
      return this.pipelineStore.createPipelineFragment(user, pipelineId, pipelineTitle, description, draft);
   }

   public List getSamplePipelines() {
      return Collections.emptyList();
   }

   public PipelineEnvelopeJson loadSamplePipeline(String samplePipelineId) {
      return null;
   }
}
