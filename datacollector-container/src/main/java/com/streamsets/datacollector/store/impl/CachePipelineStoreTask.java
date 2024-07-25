package com.streamsets.datacollector.store.impl;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.PipelineFragmentConfiguration;
import com.streamsets.datacollector.config.RuleDefinitions;
import com.streamsets.datacollector.execution.StateEventListener;
import com.streamsets.datacollector.restapi.bean.PipelineEnvelopeJson;
import com.streamsets.datacollector.store.PipelineInfo;
import com.streamsets.datacollector.store.PipelineStoreException;
import com.streamsets.datacollector.store.PipelineStoreTask;
import com.streamsets.datacollector.task.Task;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.datacollector.util.LockCache;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import javax.inject.Inject;

public class CachePipelineStoreTask implements PipelineStoreTask {
   private final PipelineStoreTask pipelineStore;
   private final ConcurrentMap pipelineInfoMap;
   private final LockCache lockCache;
   private List samplePipelines;

   @Inject
   public CachePipelineStoreTask(PipelineStoreTask pipelineStore, LockCache lockCache) {
      this.pipelineStore = pipelineStore;
      this.pipelineInfoMap = new ConcurrentHashMap();
      this.lockCache = lockCache;
   }

   public String getName() {
      return "CachePipelineStoreTask";
   }

   public void init() {
      this.pipelineStore.init();

      try {
         Iterator var1 = this.pipelineStore.getPipelines().iterator();

         while(var1.hasNext()) {
            PipelineInfo info = (PipelineInfo)var1.next();
            this.pipelineInfoMap.put(info.getPipelineId(), info);
         }

         this.samplePipelines = this.pipelineStore.getSamplePipelines();
      } catch (PipelineStoreException var3) {
         throw new RuntimeException(Utils.format("Cannot fetch list of pipelines due to: '{}'", new Object[]{var3}), var3);
      }
   }

   public void run() {
      this.pipelineStore.run();
   }

   public void waitWhileRunning() throws InterruptedException {
      this.pipelineStore.waitWhileRunning();
   }

   public void stop() {
      this.pipelineStore.stop();
      this.pipelineInfoMap.clear();
   }

   public Task.Status getStatus() {
      return this.pipelineStore.getStatus();
   }

   public PipelineConfiguration create(String user, String pipelineId, String pipelineTitle, String description, boolean isRemote, boolean draft, Map metadata) throws PipelineException {
      synchronized(this.lockCache.getLock(pipelineId)) {
         PipelineConfiguration pipelineConf = this.pipelineStore.create(user, pipelineId, pipelineTitle, description, isRemote, draft, metadata);
         if (!draft) {
            this.pipelineInfoMap.put(pipelineConf.getInfo().getPipelineId(), pipelineConf.getInfo());
         }

         return pipelineConf;
      }
   }

   public void delete(String name) throws PipelineException {
      synchronized(this.lockCache.getLock(name)) {
         this.pipelineStore.delete(name);
         this.pipelineInfoMap.remove(name);
      }
   }

   public List getPipelines() throws PipelineStoreException {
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
      return this.pipelineStore.getHistory(name);
   }

   public PipelineConfiguration save(String user, String name, String tag, String tagDescription, PipelineConfiguration pipeline, boolean encryptCredentials) throws PipelineException {
      synchronized(this.lockCache.getLock(name)) {
         PipelineConfiguration pipelineConf = this.pipelineStore.save(user, name, tag, tagDescription, pipeline, encryptCredentials);
         this.pipelineInfoMap.put(name, pipelineConf.getInfo());
         return pipelineConf;
      }
   }

   public PipelineConfiguration load(String name, String tagOrRev) throws PipelineException {
      return this.pipelineStore.load(name, tagOrRev);
   }

   public boolean hasPipeline(String name) {
      return this.pipelineInfoMap.containsKey(name);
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

   @VisibleForTesting
   PipelineStoreTask getActualStore() {
      return this.pipelineStore;
   }

   public void saveUiInfo(String name, String rev, Map uiInfo) throws PipelineException {
      this.pipelineStore.saveUiInfo(name, rev, uiInfo);
   }

   public PipelineConfiguration saveMetadata(String user, String name, String rev, Map metadata) throws PipelineException {
      synchronized(this.lockCache.getLock(name)) {
         PipelineConfiguration pipelineConf = this.pipelineStore.saveMetadata(user, name, rev, metadata);
         this.pipelineInfoMap.put(name, pipelineConf.getInfo());
         return pipelineConf;
      }
   }

   public void registerStateListener(StateEventListener stateListener) {
      this.pipelineStore.registerStateListener(stateListener);
   }

   public boolean isRemotePipeline(String name, String rev) throws PipelineStoreException {
      return this.pipelineStore.isRemotePipeline(name, rev);
   }

   public PipelineFragmentConfiguration createPipelineFragment(String user, String pipelineId, String pipelineTitle, String description, boolean draft) throws PipelineException {
      return this.pipelineStore.createPipelineFragment(user, pipelineId, pipelineTitle, description, draft);
   }

   public List getSamplePipelines() {
      return this.samplePipelines;
   }

   public PipelineEnvelopeJson loadSamplePipeline(String samplePipelineId) throws PipelineException {
      return this.pipelineStore.loadSamplePipeline(samplePipelineId);
   }
}
