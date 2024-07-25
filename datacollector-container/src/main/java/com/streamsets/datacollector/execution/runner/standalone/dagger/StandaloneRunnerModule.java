package com.streamsets.datacollector.execution.runner.standalone.dagger;

import com.streamsets.datacollector.execution.Runner;
import com.streamsets.datacollector.execution.runner.common.AsyncRunner;
import com.streamsets.datacollector.execution.runner.standalone.StandaloneRunner;
import com.streamsets.datacollector.usagestats.StatsCollector;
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
public class StandaloneRunnerModule {
   private final String name;
   private final String rev;
   private final ObjectGraph objectGraph;

   public StandaloneRunnerModule(String name, String rev, ObjectGraph objectGraph) {
      this.name = name;
      this.rev = rev;
      this.objectGraph = objectGraph;
   }

   @Provides
   public StandaloneRunner provideRunner(StatsCollector statsCollector) {
      return new StandaloneRunner(this.name, this.rev, statsCollector, this.objectGraph);
   }

   @Provides
   public Runner provideAsyncRunner(StandaloneRunner runner, @Named("runnerExecutor") SafeScheduledExecutorService asyncExecutor, @Named("runnerStopExecutor") SafeScheduledExecutorService asyncStopExecutor) {
      return new AsyncRunner(runner, asyncExecutor, asyncStopExecutor);
   }
}
