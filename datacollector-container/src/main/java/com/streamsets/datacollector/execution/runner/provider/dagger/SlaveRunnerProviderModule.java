package com.streamsets.datacollector.execution.runner.provider.dagger;

import com.streamsets.datacollector.execution.manager.RunnerProvider;
import com.streamsets.datacollector.execution.runner.provider.SlaveRunnerProviderImpl;
import dagger.Module;
import dagger.Provides;
import javax.inject.Singleton;

@Module(
   injects = {RunnerProvider.class},
        complete = false,
   library = true
)
public class SlaveRunnerProviderModule {
   @Provides
   @Singleton
   public RunnerProvider provideRunnerProvider(SlaveRunnerProviderImpl runnerProvider) {
      return runnerProvider;
   }
}
