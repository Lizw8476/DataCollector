package com.streamsets.datacollector.store.impl;

import com.google.common.base.Predicate;
import com.google.common.collect.Collections2;
import com.streamsets.datacollector.main.UserGroupManager;
import com.streamsets.datacollector.restapi.bean.UserJson;
import com.streamsets.datacollector.store.AclStoreTask;
import com.streamsets.datacollector.store.PipelineInfo;
import com.streamsets.datacollector.store.PipelineStoreTask;
import com.streamsets.datacollector.task.AbstractTask;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.datacollector.util.LockCache;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.lib.security.acl.dto.Acl;
import com.streamsets.lib.security.acl.dto.Action;
import com.streamsets.lib.security.acl.dto.Permission;
import com.streamsets.lib.security.acl.dto.ResourceType;
import com.streamsets.lib.security.acl.dto.SubjectType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

public abstract class AbstractAclStoreTask extends AbstractTask implements AclStoreTask {
   private final PipelineStoreTask pipelineStore;
   private final LockCache lockCache;
   private final UserGroupManager userGroupManager;

   AbstractAclStoreTask(PipelineStoreTask pipelineStoreTask, LockCache lockCache, UserGroupManager userGroupManager) {
      super("aclStore");
      this.pipelineStore = pipelineStoreTask;
      this.lockCache = lockCache;
      this.userGroupManager = userGroupManager;
   }

   public void validateReadPermission(String pipelineName, UserJson currentUser) throws PipelineException {
      if (!this.isPermissionGranted((String)pipelineName, EnumSet.of(Action.READ), currentUser)) {
         throw new PipelineException(ContainerError.CONTAINER_01200, new Object[]{SubjectType.USER, currentUser.getName(), Action.READ, pipelineName});
      }
   }

   public void validateWritePermission(String pipelineName, UserJson currentUser) throws PipelineException {
      if (!this.isPermissionGranted((String)pipelineName, EnumSet.of(Action.WRITE), currentUser)) {
         throw new PipelineException(ContainerError.CONTAINER_01200, new Object[]{SubjectType.USER, currentUser.getName(), Action.WRITE, pipelineName});
      }
   }

   public void validateExecutePermission(String pipelineName, UserJson currentUser) throws PipelineException {
      if (!this.isPermissionGranted((String)pipelineName, EnumSet.of(Action.EXECUTE), currentUser)) {
         throw new PipelineException(ContainerError.CONTAINER_01200, new Object[]{SubjectType.USER, currentUser.getName(), Action.EXECUTE, pipelineName});
      }
   }

   public boolean isPermissionGranted(String pipelineName, Set actions, UserJson currentUser) throws PipelineException {
      if (currentUser != null && !this.isUserAdmin(currentUser)) {
         Acl acl = this.getAcl(pipelineName);
         if (acl == null) {
            PipelineInfo pipelineInfo = this.pipelineStore.getInfo(pipelineName);
            return pipelineInfo.getCreator().equals(currentUser.getName());
         } else {
            return this.isPermissionGranted(acl, actions, currentUser);
         }
      } else {
         return true;
      }
   }

   public void updateSubjectsInAcls(Map subjectToSubjectMapping) throws PipelineException {
      Iterator var2 = this.pipelineStore.getPipelines().iterator();

      while(var2.hasNext()) {
         PipelineInfo pipelineInfo = (PipelineInfo)var2.next();
         String pipelineName = pipelineInfo.getPipelineId();
         synchronized(this.lockCache.getLock(pipelineName)) {
            this.updateSubjectsInAcls(pipelineName, subjectToSubjectMapping);
         }
      }

   }

   private void updateSubjectsInAcls(String pipelineName, Map subjectToSubjectMapping) throws PipelineException {
      Acl acl = this.getAcl(pipelineName);
      if (acl == null) {
         PipelineInfo pipelineInfo = this.pipelineStore.getInfo(pipelineName);
         acl = this.createAcl(pipelineInfo.getPipelineId(), ResourceType.PIPELINE, pipelineInfo.getCreated().getTime(), pipelineInfo.getCreator());
      }

      String resourceOwner = acl.getResourceOwner();
      String newResourceOwner = (String)subjectToSubjectMapping.get(resourceOwner);
      if (newResourceOwner != null && !this.userGroupManager.getGroups().contains(newResourceOwner)) {
         acl.setResourceOwner(newResourceOwner);
      }

      Iterator var6 = acl.getPermissions().iterator();

      while(var6.hasNext()) {
         Permission permission = (Permission)var6.next();
         if (permission != null) {
            String lastModifiedBy = permission.getLastModifiedBy();
            String newModifiedBy = (String)subjectToSubjectMapping.get(lastModifiedBy);
            if (newModifiedBy != null) {
               permission.setLastModifiedBy(newModifiedBy);
            }

            String subjectId = permission.getSubjectId();
            String newSubjectId = (String)subjectToSubjectMapping.get(subjectId);
            if (newSubjectId != null) {
               permission.setSubjectId(newSubjectId);
               if (this.userGroupManager.getGroups().contains(newSubjectId)) {
                  permission.setSubjectType(SubjectType.GROUP);
               } else {
                  permission.setSubjectType(SubjectType.USER);
               }
            }
         }
      }

      this.saveAcl(pipelineName, acl);
   }

   private boolean isPermissionGranted(Acl acl, Set actions, UserJson currentUser) {
      boolean permissionGranted = false;
      List subjectIds = new ArrayList();
      subjectIds.add(currentUser.getName());
      if (currentUser.getGroups() != null) {
         subjectIds.addAll(currentUser.getGroups());
      }

      Collection permissions = this.filterPermission(acl, subjectIds);
      Iterator var7 = permissions.iterator();

      while(var7.hasNext()) {
         Permission permission = (Permission)var7.next();
         permissionGranted = permission != null && permission.getActions().containsAll(actions);
         if (permissionGranted) {
            break;
         }
      }

      return permissionGranted;
   }

   private boolean isUserAdmin(UserJson user) {
      return user.getRoles() != null && (user.getRoles().contains("admin") || user.getRoles().contains("datacollector:admin"));
   }

   private Collection filterPermission(Acl acl, final List subjectIds) {
      return Collections2.filter(acl.getPermissions(), new Predicate<Permission>() {
         public boolean apply(Permission permission) {
            return subjectIds.contains(permission.getSubjectId());
         }
      });
   }

   public Map getSubjectsInAcls() throws PipelineException {
      Map subjects = new HashMap();
      Set users = new HashSet();
      Set groups = new HashSet();
      Iterator var4 = this.pipelineStore.getPipelines().iterator();

      while(true) {
         Acl acl;
         do {
            if (!var4.hasNext()) {
               subjects.put("groups", groups);
               subjects.put("users", users);
               return subjects;
            }

            PipelineInfo pipelineInfo = (PipelineInfo)var4.next();
            acl = this.getAcl(pipelineInfo.getPipelineId());
         } while(acl == null);

         users.add(acl.getResourceOwner());
         Iterator var7 = acl.getPermissions().iterator();

         while(var7.hasNext()) {
            Permission permission = (Permission)var7.next();
            if (permission.getSubjectType() == SubjectType.GROUP) {
               groups.add(permission.getSubjectId());
            } else {
               users.add(permission.getSubjectId());
            }
         }
      }
   }
}
