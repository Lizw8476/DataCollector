package com.streamsets.datacollector.execution.executor;

import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.main.SlaveRuntimeModule;
import com.streamsets.datacollector.metrics.MetricSafeScheduledExecutorService;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.dc.execution.manager.standalone.ResourceManager;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import dagger.Module;
import dagger.Provides;
import javax.inject.Named;
import javax.inject.Singleton;

@Module(
   injects = {SafeScheduledExecutorService.class},
   library = true,
   includes = {SlaveRuntimeModule.class}
)
public class SlaveExecutorModule {
   @Provides
   @Singleton
   @Named("runnerExecutor")
   public SafeScheduledExecutorService provideRunnerExecutor(Configuration configuration) {
      return new SafeScheduledExecutorService(ExecutorModule.getRunnerSize(configuration), "runner");
   }

   @Provides
   @Singleton
   @Named("runnerStopExecutor")
   public SafeScheduledExecutorService provideRunnerStopExecutor(Configuration configuration) {
      return new SafeScheduledExecutorService(ExecutorModule.getRunnerStopSize(configuration), "runnerStop");
   }

   @Provides
   @Singleton
   @Named("eventHandlerExecutor")
   public SafeScheduledExecutorService provideEventExecutor(Configuration configuration) {
      return new SafeScheduledExecutorService(ExecutorModule.getEventSize(configuration), "eventHandlerExecutor");
   }

   @Provides
   @Singleton
   @Named("syncEventsHandlerExecutor")
   public SafeScheduledExecutorService provideEventSenderHandlerExecutor(Configuration configuration) {
      return new SafeScheduledExecutorService(ExecutorModule.getSyncEventsSenderSize(configuration), "syncEventsHandlerExecutor");
   }

   @Provides
   @Singleton
   @Named("webSocketToRestDispatcherExecutor")
   public SafeScheduledExecutorService provideWebSocketToRestDispatcherExecutor(RuntimeInfo runtimeInfo) {
      return new MetricSafeScheduledExecutorService(1, "webSocketToRestDispatcherExecutor", runtimeInfo.getMetrics());
   }

   @Provides
   @Singleton
   @Named("supportBundleExecutor")
   public SafeScheduledExecutorService provideSupportBundleExecutor(Configuration configuration) {
      return new SafeScheduledExecutorService(ExecutorModule.getBundleSize(configuration), "supportBundleExecutor");
   }

   @Provides
   @Singleton
   ResourceManager provideResourceManager(Configuration configuration) {
      return new ResourceManager(configuration);
   }
}
