package com.streamsets.datacollector.util;

import dagger.Module;
import dagger.Provides;
import javax.inject.Singleton;

@Module(
   injects = {LockCache.class},
   library = true
)
public class LockCacheModule {
   @Provides
   @Singleton
   public LockCache provideLockCache() {
      return new LockCache();
   }
}
