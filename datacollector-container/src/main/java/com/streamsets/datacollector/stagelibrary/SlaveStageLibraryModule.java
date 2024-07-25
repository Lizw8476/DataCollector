package com.streamsets.datacollector.stagelibrary;

import com.streamsets.datacollector.main.SlaveRuntimeModule;
import dagger.Module;
import dagger.Provides;
import javax.inject.Singleton;

@Module(
   injects = {StageLibraryTask.class},
   library = true,
   includes = {SlaveRuntimeModule.class}
)
public class SlaveStageLibraryModule {
   @Provides
   @Singleton
   public StageLibraryTask provideStageLibrary(ClassLoaderStageLibraryTask stageLibraryTask) {
      return stageLibraryTask;
   }
}
