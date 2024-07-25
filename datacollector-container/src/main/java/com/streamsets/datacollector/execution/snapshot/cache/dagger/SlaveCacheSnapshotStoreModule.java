package com.streamsets.datacollector.execution.snapshot.cache.dagger;

import com.streamsets.datacollector.execution.SnapshotStore;
import com.streamsets.datacollector.execution.snapshot.cache.CacheSnapshotStore;
import com.streamsets.datacollector.execution.snapshot.file.FileSnapshotStore;
import com.streamsets.datacollector.execution.snapshot.file.dagger.SlaveFileSnapshotStoreModule;
import com.streamsets.datacollector.util.LockCache;
import com.streamsets.datacollector.util.LockCacheModule;
import dagger.Module;
import dagger.Provides;
import javax.inject.Singleton;

@Module(
   injects = {SnapshotStore.class},
   library = true,
   includes = {SlaveFileSnapshotStoreModule.class, LockCacheModule.class}
)
public class SlaveCacheSnapshotStoreModule {
   @Provides
   @Singleton
   public SnapshotStore provideSnapshotStore(FileSnapshotStore fileSnapshotStore, LockCache lockCache) {
      return new CacheSnapshotStore(fileSnapshotStore, lockCache);
   }
}
