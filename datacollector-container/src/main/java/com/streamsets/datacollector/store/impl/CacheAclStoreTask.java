package com.streamsets.datacollector.store.impl;

import com.streamsets.datacollector.main.UserGroupManager;
import com.streamsets.datacollector.store.AclStoreTask;
import com.streamsets.datacollector.store.PipelineStoreException;
import com.streamsets.datacollector.store.PipelineStoreTask;
import com.streamsets.datacollector.task.Task;
import com.streamsets.datacollector.util.LockCache;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.lib.security.acl.dto.Acl;
import com.streamsets.lib.security.acl.dto.ResourceType;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import javax.inject.Inject;

public class CacheAclStoreTask extends AbstractAclStoreTask {
   private final AclStoreTask aclStore;
   private final ConcurrentMap pipelineAclMap;
   private final LockCache lockCache;

   @Inject
   public CacheAclStoreTask(AclStoreTask aclStore, PipelineStoreTask pipelineStore, LockCache lockCache, UserGroupManager userGroupManager) {
      super(pipelineStore, lockCache, userGroupManager);
      this.aclStore = aclStore;
      this.pipelineAclMap = new ConcurrentHashMap();
      this.lockCache = lockCache;
   }

   public String getName() {
      return "CacheAclStoreTask";
   }

   public void waitWhileRunning() throws InterruptedException {
      this.aclStore.waitWhileRunning();
   }

   public Task.Status getStatus() {
      return this.aclStore.getStatus();
   }

   public Acl createAcl(String name, ResourceType resourceType, long resourceCreateTime, String resourceOwner) throws PipelineStoreException {
      synchronized(this.lockCache.getLock(name)) {
         Acl acl = this.aclStore.createAcl(name, resourceType, resourceCreateTime, resourceOwner);
         this.pipelineAclMap.put(name, acl);
         return acl;
      }
   }

   public Acl saveAcl(String name, Acl acl) throws PipelineException {
      synchronized(this.lockCache.getLock(name)) {
         this.aclStore.saveAcl(name, acl);
         this.pipelineAclMap.put(name, acl);
         return acl;
      }
   }

   public Acl getAcl(String name) throws PipelineException {
      synchronized(this.lockCache.getLock(name)) {
         if (!this.pipelineAclMap.containsKey(name)) {
            Acl acl = this.aclStore.getAcl(name);
            if (acl != null) {
               this.pipelineAclMap.put(name, acl);
            }
         }

         return (Acl)this.pipelineAclMap.get(name);
      }
   }

   public void deleteAcl(String name) {
      synchronized(this.lockCache.getLock(name)) {
         this.pipelineAclMap.remove(name);
      }
   }
}
