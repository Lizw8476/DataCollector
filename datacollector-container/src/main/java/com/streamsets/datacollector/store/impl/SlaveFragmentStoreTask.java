package com.streamsets.datacollector.store.impl;

import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.PipelineFragmentConfiguration;
import com.streamsets.datacollector.config.RuleDefinitions;
import com.streamsets.datacollector.execution.StateEventListener;
import com.streamsets.datacollector.restapi.bean.PipelineEnvelopeJson;
import com.streamsets.datacollector.restapi.bean.PipelineFragmentEnvelopeJson;
import com.streamsets.datacollector.store.FragmentStoreTask;
import com.streamsets.datacollector.store.PipelineInfo;
import com.streamsets.datacollector.store.PipelineStoreException;
import com.streamsets.datacollector.store.FragmentStoreTask;
import com.streamsets.datacollector.util.PipelineException;
import org.eclipse.jetty.webapp.FragmentConfiguration;

import java.util.Collections;
import java.util.List;
import java.util.Map;

public class SlaveFragmentStoreTask implements FragmentStoreTask {
   private final FragmentStoreTask fragmentStore;

   public SlaveFragmentStoreTask(FragmentStoreTask fragmentStore) {
      this.fragmentStore = fragmentStore;
   }

   public PipelineConfiguration create(String user, String pipelineId, String pipelineTitle, String description, boolean isRemote, boolean draft, Map metadata) throws PipelineStoreException {
      throw new UnsupportedOperationException();
   }

   public void delete(String name) throws PipelineStoreException {
      throw new UnsupportedOperationException();
   }

   public List<PipelineInfo> getFragments() throws PipelineStoreException {
      return this.fragmentStore.getFragments();
   }

   public PipelineInfo getInfo(String name) throws PipelineException {
      return this.fragmentStore.getInfo(name);
   }

   public List getHistory(String name) throws PipelineException {
      return this.fragmentStore.getHistory(name);
   }

   public PipelineFragmentConfiguration save(String name, String user, String tag, String tagDescription, PipelineFragmentConfiguration pipeline, boolean encryptCredentials) throws PipelineException {
      return this.fragmentStore.save(name, user, tag, tagDescription, pipeline, encryptCredentials);
   }

   public PipelineFragmentConfiguration load(String name, String tagOrRev) throws PipelineException {
      return this.fragmentStore.load(name, tagOrRev);
   }

   public boolean hasFragment(String name) throws PipelineException {
      return this.fragmentStore.hasFragment(name);
   }

   public RuleDefinitions retrieveRules(String name, String tagOrRev) throws PipelineException {
      return this.fragmentStore.retrieveRules(name, tagOrRev);
   }

   public RuleDefinitions storeRules(String pipelineName, String tag, RuleDefinitions ruleDefinitions, boolean draft) throws PipelineException {
      return this.fragmentStore.storeRules(pipelineName, tag, ruleDefinitions, draft);
   }

   public boolean deleteRules(String name) throws PipelineException {
      return this.fragmentStore.deleteRules(name);
   }

   public String getName() {
      return "SlaveFragmentStoreTask";
   }

   public void init() {
      this.fragmentStore.init();
   }

   public void run() {
      this.fragmentStore.run();
   }

   public void waitWhileRunning() throws InterruptedException {
      this.fragmentStore.waitWhileRunning();
   }

   public void stop() {
      this.fragmentStore.stop();
   }

   public Status getStatus() {
      return this.fragmentStore.getStatus();
   }

   public void saveUiInfo(String name, String rev, Map uiInfo) throws PipelineStoreException {
   }

   public PipelineConfiguration saveMetadata(String user, String name, String rev, Map metadata) throws PipelineStoreException {
      return null;
   }

   public void registerStateListener(StateEventListener stateListener) {
   }

   public boolean isRemoteFragment(String name, String rev) throws PipelineStoreException {
      return false;
   }
   public List getSampleFragments() {
      return Collections.emptyList();
   }

   public PipelineFragmentEnvelopeJson loadSampleFragment(String sampleFragmentId) {
      return null;
   }
}
