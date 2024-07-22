package com.streamsets.datacollector.store.impl;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Predicate;
import com.google.common.collect.Collections2;
import com.streamsets.datacollector.config.PipelineFragmentConfiguration;
import com.streamsets.datacollector.config.RuleDefinitions;
import com.streamsets.datacollector.execution.StateEventListener;
import com.streamsets.datacollector.restapi.bean.PipelineFragmentEnvelopeJson;
import com.streamsets.datacollector.restapi.bean.UserJson;
import com.streamsets.datacollector.store.AclStoreTask;
import com.streamsets.datacollector.store.FragmentStoreTask;
import com.streamsets.datacollector.store.PipelineInfo;
import com.streamsets.datacollector.store.PipelineStoreException;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.lib.security.acl.dto.Action;
import com.streamsets.lib.security.acl.dto.ResourceType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;
import java.util.*;

public class AclFragmentStoreTask implements FragmentStoreTask {
   private static final Logger LOG = LoggerFactory.getLogger(AclFragmentStoreTask.class);
   private final FragmentStoreTask fragmentStore;
   private final AclStoreTask aclStore;
   private final UserJson currentUser;

   @Inject
   public AclFragmentStoreTask(FragmentStoreTask fragmentStore, AclStoreTask aclStore, UserJson currentUser) {
      this.fragmentStore = fragmentStore;
      this.aclStore = aclStore;
      this.currentUser = currentUser;
   }

   public String getName() {
      return "AclFragmentStoreTask";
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

   public PipelineFragmentConfiguration create(String user, String fragmentId, String fragmentTitle, String description, boolean isRemote, boolean draft, Map metadata) throws PipelineException {
      PipelineFragmentConfiguration fragmentConf = this.fragmentStore.create(user, fragmentId, fragmentTitle, description, isRemote, draft, metadata);
      if (!draft) {
         this.aclStore.createAcl(fragmentId, ResourceType.FRAGEMENT, System.currentTimeMillis(), user);
      }

      return fragmentConf;
   }

   public void delete(String name) throws PipelineException {
      this.aclStore.validateWritePermission(name, this.currentUser);
      this.fragmentStore.delete(name);
      this.aclStore.deleteAcl(name);
   }

   public List getFragments() throws PipelineStoreException {
      return new ArrayList(this.filterFragmentBasedOnReadAcl());
   }

   public PipelineInfo getInfo(String name) throws PipelineException {
      this.aclStore.validateReadPermission(name, this.currentUser);
      return this.fragmentStore.getInfo(name);
   }

   public List getHistory(String name) throws PipelineException {
      this.aclStore.validateReadPermission(name, this.currentUser);
      return this.fragmentStore.getHistory(name);
   }

   public PipelineFragmentConfiguration save(String user, String name, String tag, String tagDescription, PipelineFragmentConfiguration fragment, boolean encryptCredentials) throws PipelineException {
      this.aclStore.validateWritePermission(name, this.currentUser);
      return this.fragmentStore.save(user, name, tag, tagDescription, fragment, encryptCredentials);
   }

   public PipelineFragmentConfiguration load(String name, String tagOrRev) throws PipelineException {
      this.aclStore.validateReadPermission(name, this.currentUser);
      return this.fragmentStore.load(name, tagOrRev);
   }

   public boolean hasFragment(String name) throws PipelineException {
      this.aclStore.validateReadPermission(name, this.currentUser);
      return this.fragmentStore.hasFragment(name);
   }

   public RuleDefinitions retrieveRules(String name, String tagOrRev) throws PipelineException {
      this.aclStore.validateReadPermission(name, this.currentUser);
      return this.fragmentStore.retrieveRules(name, tagOrRev);
   }

   public RuleDefinitions storeRules(String fragmentName, String tag, RuleDefinitions ruleDefinitions, boolean draft) throws PipelineException {
      if (!draft) {
         this.aclStore.validateWritePermission(fragmentName, this.currentUser);
      }

      return this.fragmentStore.storeRules(fragmentName, tag, ruleDefinitions, draft);
   }

   public boolean deleteRules(String name) throws PipelineException {
      this.aclStore.validateWritePermission(name, this.currentUser);
      return this.fragmentStore.deleteRules(name);
   }

   @VisibleForTesting
   FragmentStoreTask getActualStore() {
      return this.fragmentStore;
   }

   public void saveUiInfo(String name, String rev, Map uiInfo) throws PipelineException {
      this.aclStore.validateWritePermission(name, this.currentUser);
      this.fragmentStore.saveUiInfo(name, rev, uiInfo);
   }

   public PipelineFragmentConfiguration saveMetadata(String user, String name, String rev, Map metadata) throws PipelineException {
      this.aclStore.validateWritePermission(name, this.currentUser);
      return this.fragmentStore.saveMetadata(user, name, rev, metadata);
   }

   public void registerStateListener(StateEventListener stateListener) {
      this.fragmentStore.registerStateListener(stateListener);
   }

   public boolean isRemoteFragment(String name, String rev) throws PipelineStoreException {
      return this.fragmentStore.isRemoteFragment(name, rev);
   }

   private Collection filterFragmentBasedOnReadAcl() throws PipelineStoreException {
      return Collections2.filter(this.fragmentStore.getFragments(), new Predicate<PipelineInfo>() {
         public boolean apply(PipelineInfo fragmentInfo) {
            try {
               return AclFragmentStoreTask.this.aclStore.isPermissionGranted(fragmentInfo.getPipelineId(), EnumSet.of(Action.READ), AclFragmentStoreTask.this.currentUser);
            } catch (PipelineException var3) {
               AclFragmentStoreTask.LOG.warn("Failed to validate ACL");
               return false;
            }
         }
      });
   }

   public List getSampleFragments() throws PipelineStoreException {
      return this.fragmentStore.getSampleFragments();
   }

   public PipelineFragmentEnvelopeJson loadSampleFragment(String samplePipelineFragmentId) throws PipelineException {
      return this.fragmentStore.loadSampleFragment(samplePipelineFragmentId);
   }
}
