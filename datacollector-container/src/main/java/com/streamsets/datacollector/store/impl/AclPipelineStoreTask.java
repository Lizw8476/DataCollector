package com.streamsets.datacollector.store.impl;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Predicate;
import com.google.common.collect.Collections2;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.PipelineFragmentConfiguration;
import com.streamsets.datacollector.config.RuleDefinitions;
import com.streamsets.datacollector.execution.StateEventListener;
import com.streamsets.datacollector.restapi.bean.PipelineEnvelopeJson;
import com.streamsets.datacollector.restapi.bean.UserJson;
import com.streamsets.datacollector.store.AclStoreTask;
import com.streamsets.datacollector.store.PipelineInfo;
import com.streamsets.datacollector.store.PipelineStoreException;
import com.streamsets.datacollector.store.PipelineStoreTask;
import com.streamsets.datacollector.task.Task;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.lib.security.acl.dto.Action;
import com.streamsets.lib.security.acl.dto.ResourceType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AclPipelineStoreTask implements PipelineStoreTask {
   private static final Logger LOG = LoggerFactory.getLogger(AclPipelineStoreTask.class);
   private final PipelineStoreTask pipelineStore;
   private final AclStoreTask aclStore;
   private final UserJson currentUser;

   @Inject
   public AclPipelineStoreTask(PipelineStoreTask pipelineStore, AclStoreTask aclStore, UserJson currentUser) {
      this.pipelineStore = pipelineStore;
      this.aclStore = aclStore;
      this.currentUser = currentUser;
   }

   public String getName() {
      return "AclPipelineStoreTask";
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

   public PipelineConfiguration create(String user, String pipelineId, String pipelineTitle, String description, boolean isRemote, boolean draft, Map metadata) throws PipelineException {
      PipelineConfiguration pipelineConf = this.pipelineStore.create(user, pipelineId, pipelineTitle, description, isRemote, draft, metadata);
      if (!draft) {
         this.aclStore.createAcl(pipelineId, ResourceType.PIPELINE, System.currentTimeMillis(), user);
      }

      return pipelineConf;
   }

   public void delete(String name) throws PipelineException {
      this.aclStore.validateWritePermission(name, this.currentUser);
      this.pipelineStore.delete(name);
      this.aclStore.deleteAcl(name);
   }

   public List getPipelines() throws PipelineStoreException {
      return new ArrayList(this.filterPipelineBasedOnReadAcl());
   }

   public PipelineInfo getInfo(String name) throws PipelineException {
      this.aclStore.validateReadPermission(name, this.currentUser);
      return this.pipelineStore.getInfo(name);
   }

   public List getHistory(String name) throws PipelineException {
      this.aclStore.validateReadPermission(name, this.currentUser);
      return this.pipelineStore.getHistory(name);
   }

   public PipelineConfiguration save(String user, String name, String tag, String tagDescription, PipelineConfiguration pipeline, boolean encryptCredentials) throws PipelineException {
      this.aclStore.validateWritePermission(name, this.currentUser);
      return this.pipelineStore.save(user, name, tag, tagDescription, pipeline, encryptCredentials);
   }

   public PipelineConfiguration load(String name, String tagOrRev) throws PipelineException {
      this.aclStore.validateReadPermission(name, this.currentUser);
      return this.pipelineStore.load(name, tagOrRev);
   }

   public boolean hasPipeline(String name) throws PipelineException {
      this.aclStore.validateReadPermission(name, this.currentUser);
      return this.pipelineStore.hasPipeline(name);
   }

   public RuleDefinitions retrieveRules(String name, String tagOrRev) throws PipelineException {
      this.aclStore.validateReadPermission(name, this.currentUser);
      return this.pipelineStore.retrieveRules(name, tagOrRev);
   }

   public RuleDefinitions storeRules(String pipelineName, String tag, RuleDefinitions ruleDefinitions, boolean draft) throws PipelineException {
      if (!draft) {
         this.aclStore.validateWritePermission(pipelineName, this.currentUser);
      }

      return this.pipelineStore.storeRules(pipelineName, tag, ruleDefinitions, draft);
   }

   public boolean deleteRules(String name) throws PipelineException {
      this.aclStore.validateWritePermission(name, this.currentUser);
      return this.pipelineStore.deleteRules(name);
   }

   @VisibleForTesting
   PipelineStoreTask getActualStore() {
      return this.pipelineStore;
   }

   public void saveUiInfo(String name, String rev, Map uiInfo) throws PipelineException {
      this.aclStore.validateWritePermission(name, this.currentUser);
      this.pipelineStore.saveUiInfo(name, rev, uiInfo);
   }

   public PipelineConfiguration saveMetadata(String user, String name, String rev, Map metadata) throws PipelineException {
      this.aclStore.validateWritePermission(name, this.currentUser);
      return this.pipelineStore.saveMetadata(user, name, rev, metadata);
   }

   public void registerStateListener(StateEventListener stateListener) {
      this.pipelineStore.registerStateListener(stateListener);
   }

   public boolean isRemotePipeline(String name, String rev) throws PipelineStoreException {
      return this.pipelineStore.isRemotePipeline(name, rev);
   }

   private Collection filterPipelineBasedOnReadAcl() throws PipelineStoreException {
      return Collections2.filter(this.pipelineStore.getPipelines(), new Predicate<PipelineInfo>() {
         public boolean apply(PipelineInfo pipelineInfo) {
            try {
               return AclPipelineStoreTask.this.aclStore.isPermissionGranted(pipelineInfo.getPipelineId(), EnumSet.of(Action.READ), AclPipelineStoreTask.this.currentUser);
            } catch (PipelineException var3) {
               AclPipelineStoreTask.LOG.warn("Failed to validate ACL");
               return false;
            }
         }
      });
   }

   public PipelineFragmentConfiguration createPipelineFragment(String user, String pipelineId, String pipelineTitle, String description, boolean draft) throws PipelineException {
      return this.pipelineStore.createPipelineFragment(user, pipelineId, pipelineTitle, description, draft);
   }

   public List getSamplePipelines() throws PipelineStoreException {
      return this.pipelineStore.getSamplePipelines();
   }

   public PipelineEnvelopeJson loadSamplePipeline(String samplePipelineId) throws PipelineException {
      return this.pipelineStore.loadSamplePipeline(samplePipelineId);
   }
}
