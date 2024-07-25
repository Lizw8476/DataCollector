package com.streamsets.datacollector.execution.runner.edge.dagger;

import com.streamsets.datacollector.execution.EventListenerManager;
import com.streamsets.datacollector.execution.Runner;
import com.streamsets.datacollector.execution.runner.common.AsyncRunner;
import com.streamsets.datacollector.execution.runner.edge.EdgeRunner;
import com.streamsets.datacollector.main.RuntimeInfo;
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
public class EdgeRunnerModule {
   private final String name;
   private final String rev;
   private final ObjectGraph objectGraph;

   public EdgeRunnerModule(String name, String rev, ObjectGraph objectGraph) {
      this.name = name;
      this.rev = rev;
      this.objectGraph = objectGraph;
   }

   @Provides
   public EdgeRunner provideEdgeRunner(Configuration configuration, RuntimeInfo runtimeInfo, EventListenerManager eventListenerManager) {
      return new EdgeRunner(this.name, this.rev, this.objectGraph);
   }

   @Provides
   public Runner provideAsyncRunner(EdgeRunner runner, @Named("runnerExecutor") SafeScheduledExecutorService asyncExecutor, @Named("runnerStopExecutor") SafeScheduledExecutorService asyncStopExecutor) {
      return new AsyncRunner(runner, asyncExecutor, asyncStopExecutor);
   }
}
