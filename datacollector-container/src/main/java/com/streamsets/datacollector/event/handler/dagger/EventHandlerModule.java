package com.streamsets.datacollector.event.handler.dagger;

import com.streamsets.datacollector.event.handler.EventHandlerTask;
import com.streamsets.datacollector.event.handler.EventHandlerTaskFactory;
import com.streamsets.datacollector.event.handler.remote.RemoteDataCollector;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import dagger.Module;
import dagger.Provides;
import javax.inject.Named;
import javax.inject.Singleton;

@Module(
   library = true,
   complete = false,
   injects = {EventHandlerTask.class, RemoteDataCollector.class}
)
public class EventHandlerModule {
   @Provides
   @Singleton
   public EventHandlerTask provideEventHandler(@Named("eventHandlerExecutor") SafeScheduledExecutorService eventHandlerExecutor, @Named("syncEventsHandlerExecutor") SafeScheduledExecutorService syncEventsHandlerExecutor, @Named("webSocketToRestDispatcherExecutor") SafeScheduledExecutorService webSocketToRestDispatcherExecutor, Configuration conf, RemoteDataCollector remoteDataCollector, BuildInfo buildInfo, RuntimeInfo runtimeInfo, StageLibraryTask stageLibraryTask) {
      return EventHandlerTaskFactory.createTask(eventHandlerExecutor, syncEventsHandlerExecutor, webSocketToRestDispatcherExecutor, conf, remoteDataCollector, buildInfo, runtimeInfo, stageLibraryTask);
   }
}
