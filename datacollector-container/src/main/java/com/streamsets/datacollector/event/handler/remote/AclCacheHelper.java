package com.streamsets.datacollector.event.handler.remote;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.store.AclStoreTask;
import com.streamsets.datacollector.store.PipelineInfo;
import com.streamsets.datacollector.store.PipelineStoreTask;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.lib.security.acl.AclDtoJsonMapper;
import com.streamsets.lib.security.acl.dto.Acl;
import com.streamsets.lib.security.acl.dto.Action;
import com.streamsets.lib.security.acl.dto.Permission;
import com.streamsets.lib.security.acl.dto.SubjectType;
import java.io.IOException;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import javax.inject.Inject;

public class AclCacheHelper {
   private Cache cache;
   private static final String REMOTE_EVENTS_ACL_CACHE_SIZE = "remote.events.acl.cache.size";
   private static final long DEFAULT_REMOTE_EVENTS_ACL_CACHE_SIZE = 1000L;
   private static final ObjectMapper objectMapper = ObjectMapperFactory.get();
   private final PipelineStoreTask pipelineStoreTask;
   private final AclStoreTask aclStoreTask;

   @Inject
   public AclCacheHelper(Configuration conf, PipelineStoreTask pipelineStoreTask, AclStoreTask aclStoreTask) {
      this.cache = CacheBuilder.newBuilder().maximumSize(conf.get("remote.events.acl.cache.size", 1000L)).build();
      this.pipelineStoreTask = pipelineStoreTask;
      this.aclStoreTask = aclStoreTask;
   }

   public Acl getAcl(String resourceId) throws PipelineException, IOException {
      Acl acl = this.aclStoreTask.getAcl(resourceId);
      if (acl != null) {
         acl = this.getIfChangedOrNull(resourceId, acl);
      } else {
         acl = this.getOrCreate(resourceId, this.pipelineStoreTask.getInfo(resourceId));
      }

      return acl;
   }

   private Acl getIfChangedOrNull(String resourceId, Acl actualAcl) throws IOException {
      boolean isChanged = true;
      Acl acl = (Acl)this.cache.getIfPresent(resourceId);
      if (acl != null && acl.getPermissions().size() == actualAcl.getPermissions().size() && objectMapper.writeValueAsString(actualAcl).equals(objectMapper.writeValueAsString(acl))) {
         isChanged = false;
      }

      Acl changedAcl = null;
      if (isChanged) {
         changedAcl = AclDtoJsonMapper.INSTANCE.cloneAcl(actualAcl);
         this.cache.put(resourceId, changedAcl);
      }

      return changedAcl;
   }

   private Acl getOrCreate(String resourceId, PipelineInfo pipelineInfo) {
      Acl acl = (Acl)this.cache.getIfPresent(resourceId);
      if (acl != null) {
         return acl;
      } else {
         acl = new Acl();
         acl.setResourceId(resourceId);
         acl.setResourceOwner(pipelineInfo.getCreator());
         acl.setResourceCreatedTime(pipelineInfo.getCreated().getTime());
         Permission permission = new Permission();
         permission.setSubjectId(pipelineInfo.getCreator());
         permission.setSubjectType(SubjectType.USER);
         permission.setActions(ImmutableList.of(Action.READ, Action.WRITE, Action.EXECUTE));
         acl.setPermissions(ImmutableList.of(permission));
         this.cache.put(resourceId, acl);
         return acl;
      }
   }

   public Set removeIfAbsent(Set localPipelineIds) {
      Set removedIds = new HashSet();
      Iterator var3 = this.cache.asMap().keySet().iterator();

      while(var3.hasNext()) {
         String resource = (String)var3.next();
         if (!localPipelineIds.contains(resource)) {
            this.cache.invalidate(resource);
            removedIds.add(resource);
         }
      }

      return removedIds;
   }
}
