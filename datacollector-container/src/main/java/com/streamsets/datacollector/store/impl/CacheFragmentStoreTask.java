package com.streamsets.datacollector.store.impl;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.config.PipelineFragmentConfiguration;
import com.streamsets.datacollector.config.PipelineFragmentConfiguration;
import com.streamsets.datacollector.config.RuleDefinitions;
import com.streamsets.datacollector.execution.StateEventListener;
import com.streamsets.datacollector.restapi.bean.PipelineEnvelopeJson;
import com.streamsets.datacollector.restapi.bean.PipelineFragmentEnvelopeJson;
import com.streamsets.datacollector.store.PipelineInfo;
import com.streamsets.datacollector.store.PipelineStoreException;
import com.streamsets.datacollector.store.FragmentStoreTask;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.datacollector.util.LockCache;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.pipeline.api.impl.Utils;

import javax.inject.Inject;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class CacheFragmentStoreTask implements FragmentStoreTask {
   private final FragmentStoreTask fragmentStore;
   private final ConcurrentMap pipelineInfoMap;
   private final LockCache lockCache;
   private List sampleFragments;

   @Inject
   public CacheFragmentStoreTask(FragmentStoreTask fragmentStore, LockCache lockCache) {
      this.fragmentStore = fragmentStore;
      this.pipelineInfoMap = new ConcurrentHashMap();
      this.lockCache = lockCache;
   }

   public String getName() {
      return "CacheFragmentStoreTask";
   }

   public void init() {
      this.fragmentStore.init();

      try {
         Iterator var1 = this.fragmentStore.getFragments().iterator();

         while(var1.hasNext()) {
            PipelineInfo info = (PipelineInfo)var1.next();
            this.pipelineInfoMap.put(info.getPipelineId(), info);
         }

         this.sampleFragments = this.fragmentStore.getSampleFragments();
      } catch (PipelineStoreException var3) {
         throw new RuntimeException(Utils.format("Cannot fetch list of pipelines due to: '{}'", new Object[]{var3}), var3);
      }
   }

   public void run() {
      this.fragmentStore.run();
   }

   public void waitWhileRunning() throws InterruptedException {
      this.fragmentStore.waitWhileRunning();
   }

   public void stop() {
      this.fragmentStore.stop();
      this.pipelineInfoMap.clear();
   }

   public Status getStatus() {
      return this.fragmentStore.getStatus();
   }

   public PipelineFragmentConfiguration create(String user, String pipelineId, String pipelineTitle, String description, boolean isRemote, boolean draft, Map metadata) throws PipelineException {
      synchronized(this.lockCache.getLock(pipelineId)) {
         PipelineFragmentConfiguration pipelineConf = this.fragmentStore.create(user, pipelineId, pipelineTitle, description, isRemote, draft, metadata);
         if (!draft) {
            this.pipelineInfoMap.put(pipelineConf.getInfo().getPipelineId(), pipelineConf.getInfo());
         }

         return pipelineConf;
      }
   }

   public void delete(String name) throws PipelineException {
      synchronized(this.lockCache.getLock(name)) {
         this.fragmentStore.delete(name);
         this.pipelineInfoMap.remove(name);
      }
   }

   public List getFragments() throws PipelineStoreException {
      return Collections.unmodifiableList(new ArrayList(this.pipelineInfoMap.values()));
   }

   public PipelineInfo getInfo(String name) throws PipelineStoreException {
      PipelineInfo pipelineInfo = (PipelineInfo)this.pipelineInfoMap.get(name);
      if (pipelineInfo == null) {
         throw new PipelineStoreException(ContainerError.CONTAINER_0200, new Object[]{name});
      } else {
         return pipelineInfo;
      }
   }

   public List getHistory(String name) throws PipelineException {
      return this.fragmentStore.getHistory(name);
   }

   public PipelineFragmentConfiguration save(String user, String name, String tag, String tagDescription, PipelineFragmentConfiguration pipeline, boolean encryptCredentials) throws PipelineException {
      synchronized(this.lockCache.getLock(name)) {
         PipelineFragmentConfiguration pipelineConf = this.fragmentStore.save(user, name, tag, tagDescription, pipeline, encryptCredentials);
         this.pipelineInfoMap.put(name, pipelineConf.getInfo());
         return pipelineConf;
      }
   }

   public PipelineFragmentConfiguration load(String name, String tagOrRev) throws PipelineException {
      return this.fragmentStore.load(name, tagOrRev);
   }

   public boolean hasFragment(String name) {
      return this.pipelineInfoMap.containsKey(name);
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

   @VisibleForTesting
   FragmentStoreTask getActualStore() {
      return this.fragmentStore;
   }

   public void saveUiInfo(String name, String rev, Map uiInfo) throws PipelineException {
      this.fragmentStore.saveUiInfo(name, rev, uiInfo);
   }

   public PipelineFragmentConfiguration saveMetadata(String user, String name, String rev, Map metadata) throws PipelineException {
      synchronized(this.lockCache.getLock(name)) {
         PipelineFragmentConfiguration pipelineConf = this.fragmentStore.saveMetadata(user, name, rev, metadata);
         this.pipelineInfoMap.put(name, pipelineConf.getInfo());
         return pipelineConf;
      }
   }

   public void registerStateListener(StateEventListener stateListener) {
      this.fragmentStore.registerStateListener(stateListener);
   }

   public boolean isRemoteFragment(String name, String rev) throws PipelineStoreException {
      return this.fragmentStore.isRemoteFragment(name, rev);
   }

   public List getSampleFragments() {
      return this.sampleFragments;
   }

   public PipelineFragmentEnvelopeJson loadSampleFragment(String samplePipelineId) throws PipelineException {
      return this.fragmentStore.loadSampleFragment(samplePipelineId);
   }
}
