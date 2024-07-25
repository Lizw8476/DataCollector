package com.streamsets.datacollector.event.handler;

import com.streamsets.datacollector.event.handler.remote.ColonCompatibleRemoteDataCollector;
import com.streamsets.datacollector.event.handler.remote.PipelineIdEncodedRemoteDatacollector;
import com.streamsets.datacollector.event.handler.remote.RemoteDataCollector;
import com.streamsets.datacollector.event.handler.remote.RemoteEventHandlerTask;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;

public class EventHandlerTaskFactory {
   private EventHandlerTaskFactory() {
   }

   public static EventHandlerTask createTask(SafeScheduledExecutorService eventHandlerExecutor, SafeScheduledExecutorService syncEventsHandlerExecutor, SafeScheduledExecutorService webSocketToRestDispatcherExecutor, Configuration conf, RemoteDataCollector remoteDataCollector, BuildInfo buildInfo, RuntimeInfo runtimeInfo, StageLibraryTask stageLibraryTask) {
      boolean isDPMEnabled = runtimeInfo.isDPMEnabled();
      String applicationToken = runtimeInfo.getAppAuthToken();
      Object eventHandlerTask;
      if (isDPMEnabled && applicationToken != null && applicationToken.trim().length() > 0 && !runtimeInfo.isClusterSlave()) {
         eventHandlerTask = new RemoteEventHandlerTask(new PipelineIdEncodedRemoteDatacollector(new ColonCompatibleRemoteDataCollector(remoteDataCollector)), eventHandlerExecutor, syncEventsHandlerExecutor, webSocketToRestDispatcherExecutor, stageLibraryTask, buildInfo, runtimeInfo, conf);
      } else {
         eventHandlerTask = new NoOpEventHandlerTask();
      }

      return (EventHandlerTask)eventHandlerTask;
   }
}
