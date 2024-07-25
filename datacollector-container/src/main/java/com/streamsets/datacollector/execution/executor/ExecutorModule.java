package com.streamsets.datacollector.execution.executor;

import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.main.RuntimeModule;
import com.streamsets.datacollector.metrics.MetricSafeScheduledExecutorService;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.dc.execution.manager.standalone.ResourceManager;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import dagger.Module;
import dagger.Provides;
import java.util.concurrent.TimeUnit;
import javax.inject.Named;
import javax.inject.Singleton;

@Module(
   injects = {SafeScheduledExecutorService.class},
   library = true,
   includes = {RuntimeModule.class}
)
public class ExecutorModule {
   @Provides
   @Singleton
   @Named("previewExecutor")
   public SafeScheduledExecutorService providePreviewExecutor(Configuration configuration, RuntimeInfo runtimeInfo) {
      return new MetricSafeScheduledExecutorService(getPreviewerSize(configuration), "preview", runtimeInfo.getMetrics());
   }

   @Provides
   @Singleton
   @Named("runnerExecutor")
   public SafeScheduledExecutorService provideRunnerExecutor(Configuration configuration, RuntimeInfo runtimeInfo) {
      return new MetricSafeScheduledExecutorService(getRunnerSize(configuration), "runner", runtimeInfo.getMetrics());
   }

   @Provides
   @Singleton
   @Named("runnerStopExecutor")
   public SafeScheduledExecutorService provideRunnerStopExecutor(Configuration configuration, RuntimeInfo runtimeInfo) {
      MetricSafeScheduledExecutorService service = new MetricSafeScheduledExecutorService(getRunnerStopSize(configuration), "runnerStop", runtimeInfo.getMetrics());
      int timeOut = configuration.get("runner_stop.thread.pool.size", 5);
      service.setKeepAliveTime((long)timeOut, TimeUnit.SECONDS);
      service.allowCoreThreadTimeOut(true);
      return service;
   }

   @Provides
   @Singleton
   @Named("managerExecutor")
   public SafeScheduledExecutorService provideManagerExecutor(Configuration configuration, RuntimeInfo runtimeInfo) {
      return new MetricSafeScheduledExecutorService(getManagerSize(configuration), "managerExecutor", runtimeInfo.getMetrics());
   }

   @Provides
   @Singleton
   @Named("eventHandlerExecutor")
   public SafeScheduledExecutorService provideEventExecutor(Configuration configuration, RuntimeInfo runtimeInfo) {
      return new MetricSafeScheduledExecutorService(getEventSize(configuration), "eventHandlerExecutor", runtimeInfo.getMetrics());
   }

   @Provides
   @Singleton
   @Named("syncEventsHandlerExecutor")
   public SafeScheduledExecutorService provideEventSenderExecutor(Configuration configuration, RuntimeInfo runtimeInfo) {
      return new MetricSafeScheduledExecutorService(getSyncEventsSenderSize(configuration), "syncEventsHandlerExecutor", runtimeInfo.getMetrics());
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
   public SafeScheduledExecutorService provideSupportBundleExecutor(Configuration configuration, RuntimeInfo runtimeInfo) {
      return new MetricSafeScheduledExecutorService(getBundleSize(configuration), "supportBundleExecutor", runtimeInfo.getMetrics());
   }

   @Provides
   @Singleton
   ResourceManager provideResourceManager(Configuration configuration) {
      return new ResourceManager(configuration);
   }

   public static int getPreviewerSize(Configuration configuration) {
      return configuration.get("previewer.thread.pool.size", 4);
   }

   public static int getRunnerSize(Configuration configuration) {
      return configuration.get("runner.thread.pool.size", 50);
   }

   public static int getRunnerStopSize(Configuration configuration) {
      return configuration.get("runner_stop.thread.pool.size", getRunnerSize(configuration));
   }

   public static int getManagerSize(Configuration configuration) {
      return configuration.get("manager.executor.thread.pool.size", 4);
   }

   public static int getEventSize(Configuration configuration) {
      return configuration.get("event.executor.thread.pool.size", getRunnerSize(configuration));
   }

   public static int getSyncEventsSenderSize(Configuration configuration) {
      return configuration.get("sync.events.sender.executor.thread.pool.size", 3);
   }

   public static int getBundleSize(Configuration configuration) {
      return configuration.get("bundle.executor.thread.pool.size", 1);
   }
}
