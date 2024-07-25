package com.streamsets.datacollector.execution.runner.cluster.dagger;

import com.streamsets.datacollector.execution.runner.cluster.ClusterRunner;
import com.streamsets.datacollector.execution.runner.cluster.SlaveCallbackManager;
import dagger.Module;
import dagger.Provides;
import javax.inject.Singleton;

@Module(
   injects = {ClusterRunner.class},
   library = true,
   complete = false
)
public class ClusterRunnerInjectorModule {
   @Provides
   @Singleton
   public SlaveCallbackManager provideSlaveCallbackManager() {
      return new SlaveCallbackManager();
   }
}
