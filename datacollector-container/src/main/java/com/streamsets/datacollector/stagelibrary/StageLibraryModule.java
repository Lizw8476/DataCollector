package com.streamsets.datacollector.stagelibrary;

import com.streamsets.datacollector.main.RuntimeModule;
import dagger.Module;
import dagger.Provides;
import javax.inject.Singleton;

@Module(
   injects = {StageLibraryTask.class},
   library = true,
   includes = {RuntimeModule.class}
)
public class StageLibraryModule {
   @Provides
   @Singleton
   public StageLibraryTask provideStageLibrary(ClassLoaderStageLibraryTask stageLibrary) {
      return stageLibrary;
   }
}
