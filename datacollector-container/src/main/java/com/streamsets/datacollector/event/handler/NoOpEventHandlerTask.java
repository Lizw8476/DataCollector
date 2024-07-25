package com.streamsets.datacollector.event.handler;

import com.streamsets.datacollector.event.dto.Event;
import com.streamsets.datacollector.event.dto.EventType;
import com.streamsets.datacollector.event.handler.remote.RemoteDataCollectorResult;
import com.streamsets.datacollector.task.AbstractTask;
import java.util.Map;
import javax.inject.Inject;

public class NoOpEventHandlerTask extends AbstractTask implements EventHandlerTask {
   @Inject
   public NoOpEventHandlerTask() {
      super("NO_OP_HANDLER_TASK");
   }

   public RemoteDataCollectorResult handleLocalEvent(Event event, EventType eventType, Map connections) {
      return RemoteDataCollectorResult.empty();
   }

   public RemoteDataCollectorResult handleRemoteEvent(Event event, EventType eventType, Map connections) {
      return RemoteDataCollectorResult.empty();
   }
}
