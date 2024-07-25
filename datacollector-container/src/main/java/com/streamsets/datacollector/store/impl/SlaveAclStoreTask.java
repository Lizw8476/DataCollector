package com.streamsets.datacollector.store.impl;

import com.streamsets.datacollector.restapi.bean.UserJson;
import com.streamsets.datacollector.store.AclStoreTask;
import com.streamsets.datacollector.store.PipelineStoreException;
import com.streamsets.datacollector.task.Task;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.lib.security.acl.dto.Acl;
import com.streamsets.lib.security.acl.dto.ResourceType;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;

public class SlaveAclStoreTask implements AclStoreTask {
   private final AclStoreTask aclStore;

   @Inject
   public SlaveAclStoreTask(AclStoreTask aclStore) {
      this.aclStore = aclStore;
   }

   public String getName() {
      return "SlaveAclStoreTask";
   }

   public void init() {
      this.aclStore.init();
   }

   public void run() {
      this.aclStore.run();
   }

   public void waitWhileRunning() throws InterruptedException {
      this.aclStore.waitWhileRunning();
   }

   public void stop() {
      this.aclStore.stop();
   }

   public Task.Status getStatus() {
      return this.aclStore.getStatus();
   }

   public Acl createAcl(String name, ResourceType resourceType, long resourceCreateTime, String resourceOwner) throws PipelineStoreException {
      return this.aclStore.createAcl(name, resourceType, resourceCreateTime, resourceOwner);
   }

   public Acl saveAcl(String name, Acl acl) throws PipelineException {
      return this.aclStore.saveAcl(name, acl);
   }

   public Acl getAcl(String name) throws PipelineException {
      return this.aclStore.getAcl(name);
   }

   public void deleteAcl(String name) {
      this.aclStore.deleteAcl(name);
   }

   public void validateReadPermission(String pipelineName, UserJson currentUser) throws PipelineException {
      this.aclStore.validateReadPermission(pipelineName, currentUser);
   }

   public void validateWritePermission(String pipelineName, UserJson currentUser) throws PipelineException {
      this.aclStore.validateWritePermission(pipelineName, currentUser);
   }

   public void validateExecutePermission(String pipelineName, UserJson currentUser) throws PipelineException {
      this.aclStore.validateExecutePermission(pipelineName, currentUser);
   }

   public boolean isPermissionGranted(String pipelineName, Set actions, UserJson currentUser) throws PipelineException {
      return this.aclStore.isPermissionGranted(pipelineName, actions, currentUser);
   }

   public void updateSubjectsInAcls(Map subjectToSubjectMapping) throws PipelineException {
      throw new UnsupportedOperationException("updateSubjectsInAcls is not allowed in Slave Mode");
   }

   public Map getSubjectsInAcls() throws PipelineException {
      throw new UnsupportedOperationException("getSubjectsInAcls is not allowed in Slave Mode");
   }
}
