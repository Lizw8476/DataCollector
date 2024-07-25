package com.streamsets.datacollector.runner.explorer.dagger;

import com.streamsets.datacollector.execution.executor.ExecutorModule;
import com.streamsets.datacollector.runner.explorer.ExplorerService;
import dagger.Module;
import dagger.Provides;
import javax.inject.Singleton;

@Module(
   injects = {ExplorerService.class},
   includes = {ExecutorModule.class}
)
public class ExplorerServiceModule {
   @Provides
   @Singleton
   public ExplorerService provideExplorerService(DataCollectorExplorerService explorerService) {
      return explorerService;
   }
}
