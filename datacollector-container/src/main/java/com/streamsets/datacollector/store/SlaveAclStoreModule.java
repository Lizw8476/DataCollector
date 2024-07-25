package com.streamsets.datacollector.store;

import com.streamsets.datacollector.store.impl.FileAclStoreTask;
import com.streamsets.datacollector.store.impl.SlaveAclStoreTask;
import dagger.Module;
import dagger.Provides;
import javax.inject.Singleton;

@Module(
   injects = {AclStoreTask.class},
   library = true,
   includes = {SlavePipelineStoreModule.class}
)
public class SlaveAclStoreModule {
   @Provides
   @Singleton
   public AclStoreTask provideAclStore(FileAclStoreTask aclStore) {
      return new SlaveAclStoreTask(aclStore);
   }
}
