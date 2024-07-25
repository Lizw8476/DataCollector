package com.streamsets.datacollector.execution.runner.provider.dagger;

import com.streamsets.datacollector.execution.manager.RunnerProvider;
import com.streamsets.datacollector.execution.runner.provider.StandaloneAndClusterRunnerProviderImpl;
import dagger.Module;
import dagger.Provides;
import javax.inject.Singleton;

@Module(
   injects = {RunnerProvider.class},
        complete = false,
   library = true
)
public class StandaloneAndClusterRunnerProviderModule {
   @Provides
   @Singleton
   public RunnerProvider provideRunnerProvider(StandaloneAndClusterRunnerProviderImpl runnerProvider) {
      return runnerProvider;
   }
}
