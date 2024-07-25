package com.streamsets.datacollector.execution.runner.slave.dagger;

import com.streamsets.datacollector.execution.EventListenerManager;
import com.streamsets.datacollector.execution.Runner;
import com.streamsets.datacollector.execution.runner.common.AsyncRunner;
import com.streamsets.datacollector.execution.runner.slave.SlaveStandaloneRunner;
import com.streamsets.datacollector.execution.runner.standalone.StandaloneRunner;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.usagestats.StatsCollector;
import com.streamsets.datacollector.util.Configuration;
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
public class SlaveRunnerModule {
   private final String name;
   private final String rev;
   private final ObjectGraph objectGraph;

   public SlaveRunnerModule(String name, String rev, ObjectGraph objectGraph) {
      this.name = name;
      this.rev = rev;
      this.objectGraph = objectGraph;
   }

   @Provides
   public SlaveStandaloneRunner provideStandaloneRunner(StatsCollector statsCollector, Configuration configuration, RuntimeInfo runtimeInfo, EventListenerManager eventListenerManager) {
      return new SlaveStandaloneRunner(new StandaloneRunner(this.name, this.rev, statsCollector, this.objectGraph), configuration, runtimeInfo, eventListenerManager);
   }

   @Provides
   public Runner provideAsyncRunner(SlaveStandaloneRunner runner, @Named("runnerExecutor") SafeScheduledExecutorService asyncExecutor, @Named("runnerStopExecutor") SafeScheduledExecutorService asyncStopExecutor) {
      return new AsyncRunner(runner, asyncExecutor, asyncStopExecutor);
   }
}
