package com.streamsets.datacollector.store;

import com.streamsets.datacollector.activation.ActivationModule;
import com.streamsets.datacollector.main.UserGroupManager;
import com.streamsets.datacollector.store.impl.CacheAclStoreTask;
import com.streamsets.datacollector.store.impl.FileAclStoreTask;
import com.streamsets.datacollector.util.LockCache;
import com.streamsets.datacollector.util.LockCacheModule;
import dagger.Module;
import dagger.Provides;
import javax.inject.Singleton;

@Module(
   injects = {AclStoreTask.class},
   library = true,
   includes = {ActivationModule.class, CachePipelineStoreModule.class, LockCacheModule.class}
)
public class CacheAclStoreModule {
   @Provides
   @Singleton
   public AclStoreTask provideAclStore(FileAclStoreTask aclStore, PipelineStoreTask pipelineStore, LockCache lockCache, UserGroupManager userGroupManager) {
      return new CacheAclStoreTask(aclStore, pipelineStore, lockCache, userGroupManager);
   }
}
