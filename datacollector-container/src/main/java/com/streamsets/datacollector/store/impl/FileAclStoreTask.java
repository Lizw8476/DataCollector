package com.streamsets.datacollector.store.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamsets.datacollector.io.DataStore;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.main.UserGroupManager;
import com.streamsets.datacollector.store.PipelineStoreException;
import com.streamsets.datacollector.store.PipelineStoreTask;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.datacollector.util.LockCache;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.lib.security.acl.AclDtoJsonMapper;
import com.streamsets.lib.security.acl.dto.Acl;
import com.streamsets.lib.security.acl.dto.Permission;
import com.streamsets.lib.security.acl.dto.ResourceType;
import com.streamsets.lib.security.acl.dto.SubjectType;
import com.streamsets.lib.security.acl.json.AclJson;
import com.streamsets.pipeline.api.impl.PipelineUtils;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import javax.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FileAclStoreTask extends AbstractAclStoreTask {
   private static final Logger LOG = LoggerFactory.getLogger(FileAclStoreTask.class);
   private final PipelineStoreTask pipelineStore;
   private final LockCache lockCache;
   public static final String ACL_FILE = "acl.json";
   private Path storeDir;
   private final ObjectMapper json = ObjectMapperFactory.get();

   @Inject
   public FileAclStoreTask(RuntimeInfo runtimeInfo, PipelineStoreTask pipelineStoreTask, LockCache lockCache, UserGroupManager userGroupManager) {
      super(pipelineStoreTask, lockCache, userGroupManager);
      this.pipelineStore = pipelineStoreTask;
      this.lockCache = lockCache;
      this.storeDir = Paths.get(runtimeInfo.getDataDir(), "pipelines");
   }

   private Path getPipelineDir(String name) {
      return this.storeDir.resolve(PipelineUtils.escapedPipelineName(name));
   }

   private Path getPipelineAclFile(String name) {
      return this.getPipelineDir(name).resolve("acl.json");
   }

   public void initTask() {
   }

   public Acl createAcl(String pipelineName, ResourceType resourceType, long resourceCreateTime, String resourceOwner) throws PipelineStoreException {
      synchronized(this.lockCache.getLock(pipelineName)) {
         Acl acl = new Acl();
         acl.setResourceId(pipelineName);
         acl.setResourceOwner(resourceOwner);
         acl.setResourceType(resourceType);
         acl.setResourceCreatedTime(resourceCreateTime);
         acl.setLastModifiedBy(resourceOwner);
         acl.setLastModifiedOn(resourceCreateTime);
         Permission ownerPermission = new Permission();
         ownerPermission.setSubjectId(resourceOwner);
         ownerPermission.setSubjectType(SubjectType.USER);
         ownerPermission.setLastModifiedOn(resourceCreateTime);
         ownerPermission.setLastModifiedBy(resourceOwner);
         ownerPermission.getActions().addAll(resourceType.getActions());
         acl.getPermissions().add(ownerPermission);
         this.saveAcl(pipelineName, acl);
         return acl;
      }
   }

   public Acl saveAcl(String pipelineName, Acl acl) throws PipelineStoreException {
      synchronized(this.lockCache.getLock(pipelineName)) {
         DataStore dataStore = new DataStore(this.getPipelineAclFile(pipelineName).toFile());

         try {
            OutputStream os = dataStore.getOutputStream();

            try {
               ObjectMapperFactory.get().writeValue(os, AclDtoJsonMapper.INSTANCE.toAclJson(acl));
               dataStore.commit(os);
            } catch (Throwable var16) {
               if (os != null) {
                  try {
                     os.close();
                  } catch (Throwable var15) {
                     var16.addSuppressed(var15);
                  }
               }

               throw var16;
            }

            if (os != null) {
               os.close();
            }
         } catch (IOException var17) {
            throw new PipelineStoreException(ContainerError.CONTAINER_0406, new Object[]{pipelineName, var17.toString(), var17});
         } finally {
            dataStore.release();
         }

         return acl;
      }
   }

   public Acl getAcl(String pipelineName) throws PipelineException {
      return this.getAcl(pipelineName, false);
   }

   private Acl getAcl(String pipelineName, boolean checkExistence) throws PipelineException {
      synchronized(this.lockCache.getLock(pipelineName)) {
         if (checkExistence && !this.pipelineStore.hasPipeline(pipelineName)) {
            throw new PipelineStoreException(ContainerError.CONTAINER_0200, new Object[]{pipelineName});
         } else {
            Path aclFilePath = this.getPipelineAclFile(pipelineName);
            if (Files.exists(aclFilePath, new LinkOption[0])) {
               Acl var7;
               try {
                  InputStream aclFile = Files.newInputStream(this.getPipelineAclFile(pipelineName));

                  try {
                     AclJson aclJsonBean = (AclJson)this.json.readValue(aclFile, AclJson.class);
                     var7 = AclDtoJsonMapper.INSTANCE.asAclDto(aclJsonBean);
                  } catch (Throwable var10) {
                     if (aclFile != null) {
                        try {
                           aclFile.close();
                        } catch (Throwable var9) {
                           var10.addSuppressed(var9);
                        }
                     }

                     throw var10;
                  }

                  if (aclFile != null) {
                     aclFile.close();
                  }
               } catch (Exception var11) {
                  throw new PipelineStoreException(ContainerError.CONTAINER_0206, new Object[]{pipelineName, var11});
               }

               return var7;
            } else {
               return null;
            }
         }
      }
   }

   public void deleteAcl(String name) {
   }
}
