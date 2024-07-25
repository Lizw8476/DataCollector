package com.streamsets.datacollector.execution.runner.cluster.dagger;

import com.streamsets.datacollector.execution.Runner;
import com.streamsets.datacollector.execution.runner.cluster.ClusterRunner;
import com.streamsets.datacollector.execution.runner.common.AsyncRunner;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import dagger.Module;
import dagger.ObjectGraph;
import dagger.Provides;
import javax.inject.Named;

@Module(
   injects = {Runner.class},
   library = true,
   complete = false
)
public class ClusterRunnerModule {
   private final String name;
   private final String rev;
   private ObjectGraph objectGraph;

   public ClusterRunnerModule(String name, String rev, ObjectGraph objectGraph) {
      this.name = name;
      this.rev = rev;
      this.objectGraph = objectGraph;
   }

   @Provides
   public ClusterRunner provideRunner() {
      this.objectGraph = this.objectGraph.plus(new Object[]{new ClusterMetricEventRunnableModule(this.name, this.rev)});
      return new ClusterRunner(this.name, this.rev, this.objectGraph);
   }

   @Provides
   public Runner provideAsyncRunner(ClusterRunner runner, @Named("runnerExecutor") SafeScheduledExecutorService asyncExecutor, @Named("runnerStopExecutor") SafeScheduledExecutorService asyncStopExecutor) {
      return new AsyncRunner(runner, asyncExecutor, asyncStopExecutor);
   }
}
