package com.streamsets.datacollector.blobstore;

import com.streamsets.datacollector.main.RuntimeInfo;
import dagger.Module;
import dagger.Provides;
import javax.inject.Singleton;

@Module(
   injects = {BlobStoreTask.class},
   library = true,
   complete = false
)
public class BlobStoreModule {
   @Provides
   @Singleton
   public BlobStoreTask provideBlobStoreTask(RuntimeInfo runtimeInfo) {
      return new BlobStoreTaskImpl(runtimeInfo);
   }
}
